"""Independent API contract checks. Real account access is opt-in and local."""
import math
import os
import time
from getpass import getpass

import allure
import pytest
import requests


def has_reading(payload):
    """Match the first page used by the app without retaining device identifiers."""
    def number(data, key):
        value = data.get(key)
        if isinstance(value, dict):
            value = value.get("value")
        if isinstance(value, bool):
            return False
        try:
            return math.isfinite(float(value))
        except (ValueError, TypeError, OverflowError):
            return False

    if not isinstance(payload, dict) or not isinstance(payload.get("devices"), list):
        return False
    for device in payload["devices"][:50]:
        if not isinstance(device, dict):
            continue
        data, info = device.get("data"), device.get("info")
        if not isinstance(info, dict) or not isinstance(info.get("mac"), str) or not info["mac"].strip():
            continue
        if isinstance(data, dict) and all(number(data, key) for key in
                                         ("temperature", "humidity", "co2", "timestamp")):
            return True
    return False


@allure.feature("Cloud data contract")
@pytest.mark.parametrize("change,expected", [
    ({}, True),
    ({"co2": "812"}, True),
    ({"humidity": None}, False),
    ({"co2": {"value": "NaN"}}, False),
    ({"temperature": -4}, True),
    ({"timestamp": {}}, False),
])
def test_sensor_payload(change, expected):
    data = {"temperature": {"value": 21.3}, "humidity": 40,
            "co2": {"value": 700}, "timestamp": 1750000000, **change}
    sensor = {"info": {"mac": "DEMO"}, "data": data}
    assert has_reading({"devices": [{}, sensor]}) is expected


@allure.feature("Cloud data contract")
@pytest.mark.parametrize("payload", [None, {}, {"devices": []}, {"devices": [None]},
                                      {"devices": [{"data": {}}]}])
def test_no_compatible_device(payload):
    assert not has_reading(payload)


def live_check():
    # Keep secrets, server responses and headers out of assertion diffs and reports.
    try:
        key = getpass("App Key: ").strip()
        secret = getpass("App Secret: ").strip()
        if not key or not secret:
            return "Missing credentials"
        with requests.Session() as session:
            session.trust_env = False
            token = session.post("https://oauth.cleargrass.com/oauth2/token",
                                 auth=(key, secret), timeout=15, allow_redirects=False,
                                 data={"grant_type": "client_credentials",
                                       "scope": "device_full_access"})
            if token.status_code != 200:
                return f"OAuth HTTP {token.status_code}"
            access = token.json()["access_token"]
            devices = session.get("https://apis.cleargrass.com/v1/apis/devices",
                                  headers={"Authorization": f"Bearer {access}"},
                                  params={"limit": 50, "timestamp": time.time_ns() // 1_000_000},
                                  timeout=15, allow_redirects=False)
            if devices.status_code != 200:
                return f"Devices HTTP {devices.status_code}"
            if not has_reading(devices.json()):
                return "No complete CO2 reading in first 50 devices"
    except (requests.RequestException, KeyError, ValueError, TypeError):
        return "Network or response format error"
    return None


@pytest.mark.skipif(bool(os.getenv("CI")) or os.getenv("QINGPING_LIVE") != "1",
                    reason="Local opt-in only")
def test_live_sensor():
    result = live_check()
    if result:
        pytest.fail(result, pytrace=False)
