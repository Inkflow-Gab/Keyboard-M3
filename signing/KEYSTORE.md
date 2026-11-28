# Ключ подписи

Один ключ на все релизы. Пока приложение подписано одним и тем же ключом, новая версия
ставится **поверх старой** — без удаления и без потери настроек, словаря и выученных слов.

| Что | Значение |
| --- | --- |
| Файл | `signing/release.jks` |
| Тип | JKS, ключ RSA 4096, срок 10000 дней |
| Alias | `keyboard` |
| Пароль хранилища | `keyboard-m3-store` |
| Пароль ключа | `keyboard-m3-store` |
| Сертификат | `C=PH, O=Inkflow-Gab, OU=Inkflow-Gab, CN=Expressive Keyboard` |
| SHA-256 сертификата | `da2c3d7c6d894d05842db29f71b5dde79d1b5d29419f8bd09977e6bc0f5ddf55` |

Отпечаток печатается в журнале сборки шагом **Show release certificate fingerprint** —
если он совпадает с таблицей, APK подписан этим ключом и встанет поверх прошлой версии.

Сборка берёт эти значения из `local.properties` (`RELEASE_STORE_FILE`,
`RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) — CI дописывает их
сам в шаге **Prepare release keystore**.

## Перенос ключа в секреты (необязательно)

Если не хочется держать keystore в репозитории, задайте секреты репозитория
(`Settings → Secrets and variables → Actions`):

```
KEYSTORE_BASE64     base64 -w0 signing/release.jks
KEYSTORE_PASSWORD   keyboard-m3-store
KEY_ALIAS           keyboard
KEY_PASSWORD        keyboard-m3-store
```

CI увидит `KEYSTORE_BASE64` и возьмёт ключ из секрета, а не из репозитория.

## Важно

- **Не теряйте ключ.** С новым ключом приложение придётся один раз переустановить
  (Android не пустит APK, подписанный другим ключом, поверх установленного).
- `*.jks` в `.gitignore` закрыт, для этого файла сделано исключение.
- Для локальной сборки:

  ```properties
  # local.properties
  RELEASE_STORE_FILE=signing/release.jks
  RELEASE_STORE_PASSWORD=keyboard-m3-store
  RELEASE_KEY_ALIAS=keyboard
  RELEASE_KEY_PASSWORD=keyboard-m3-store
  ```
