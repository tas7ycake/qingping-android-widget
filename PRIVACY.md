# Privacy and data flow

**English** · [Русский](#данные-и-конфиденциальность)

The app uses the internet to contact Qingping directly. There is no project-operated server, advertising, analytics or remote crash reporting.

| Destination | Data and purpose |
| --- | --- |
| `oauth.cleargrass.com/oauth2/token` | Exchanges the App Key and App Secret over HTTPS for a token using the `device_full_access` scope. |
| `apis.cleargrass.com/v1/apis/devices` | Sends the bearer token, request timestamp and page size to retrieve up to 50 devices and their last readings. |

The scope is broader than the two requests the app makes. Treat the secret and token as private. The app does not change settings or device bindings. Qingping processes API requests under its own policies.

The phone keeps credentials and the current token encrypted using AES-GCM with an Android Keystore key. App-private preferences also hold the **last selected device record in plain text**, including device name, MAC, group details if supplied, sensor values and timestamp. The app stores the latest sync error. Android backup is disabled in the manifest. The launcher can show readings to anyone who can see your home screen.

Use **Удалить данные с телефона** in the app to clear the local credentials, cached record and error. The operation does not remove devices from your account or revoke credentials at Qingping. Revoke exposed keys separately on the developer platform.

## Данные и конфиденциальность

Телефон обращается напрямую к Qingping. У проекта нет своего сервера, рекламы, аналитики или удалённого сбора ошибок. Адреса запросов указаны в таблице выше.

Ключи передаются по HTTPS для получения токена с правом `device_full_access`. Это право шире выполняемых действий. Приложение получает список устройств и показания, не меняет настройки и привязки. Обработку запросов на стороне Qingping определяет производитель.

Ключи и токен зашифрованы с помощью AES-GCM и Android Keystore. В закрытых настройках приложения **без дополнительного шифрования** хранится последняя запись выбранного устройства, включая имя, MAC, сведения о группе при их наличии, измерения и время. Также сохраняется последняя ошибка синхронизации. Резервное копирование отключено в манифесте. Показания на виджете видны всем, кто видит рабочий стол.

«Удалить данные с телефона» очищает локальные данные. Датчик остаётся в аккаунте. Если секрет раскрыт, отзови его отдельно на платформе разработчиков Qingping.
