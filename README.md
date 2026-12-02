# POVA DSU Manager

Проект основан на исходном DSU Launcher в этом репозитории и адаптируется под TECNO POVA 5
(TECNO-LH7n), Android 14 / HiOS 14, MediaTek MT6789, arm64-v8a.

## Сборка APK
GitHub Actions workflow **Build APK** собирает debug APK через `gradle assembleDebug`.
APK появляется в Artifacts запуска workflow.

## Что делает приложение
- Выбор локального GSI-файла `.img`, `.img.gz` или `.img.xz`.
- Проверка доступности файла и свободного места в /data.
- Запуск штатного компонента Android DSU.
- Просмотр статуса через `gsi_tool`.
- Включение только на одну загрузку, отключение и удаление DSU-образа с подтверждением.
- Material You / динамические цвета Android 12+.

## Защитные ограничения
- Нет поля произвольной root-команды.
- Нет постоянного включения DSU.
- Нет команд записи в boot, system, vendor, vbmeta или слоты.
- Удаление касается только данных DSU и требует подтверждения.
- Приложение не перезагружает телефон автоматически.

## Совместимость и предупреждения
Наличие пункта DSU Loader и Treble не гарантирует, что конкретная сборка HiOS разрешает установку
произвольного локального GSI. Приложение использует штатный компонент `com.android.dynsystem`
и `gsi_tool`; их доступность и поведение нужно проверить на устройстве.
Перед установкой убедись, что образ подходит для архитектуры и схемы разделов устройства.
Этот проект пока не считается проверенным на TECNO POVA 5.


## POVA DSU Manager 1.3.0

- Material You dashboard and custom adaptive launcher icon.
- GSI catalogue pages for Android 13–17, with curated project entries and GitHub Releases downloads.
- GSI downloads are saved to the public Download folder; the app does not automatically install downloaded images.
- Android 17 entries are experimental. Compatibility with TECNO POVA 5 must be checked separately.
- 4PDA links and the unverified `gsi_tool` / DSU install command path are not part of this interface.
