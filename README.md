# Кирпичи на LibGDX

Учебная 2D-игра на Java. Ведите ракетку мышью или пальцем и разбейте 21 кирпич. Клик, касание или пробел запускают мяч. После победы или промаха нажмите ещё раз, чтобы подготовить новый раунд.

[Сыграть на Game100](https://game100.ru/bricks/) · [Пошаговый разбор игры](https://telegra.ph/Pervaya-igra-na-LibGDX-dlya-kompyutera-Android-i-brauzera-11-27)

## Подготовка

Установите JDK 17 и Android SDK с платформой API 36. Откройте корень проекта в Android Studio и дождитесь синхронизации Gradle. Укажите путь к SDK через Android Studio или переменную среды `ANDROID_HOME`. В Windows поместите проект в каталог без кириллицы в пути, например `C:\dev\bricks`.

## Запуск

Команды для Windows PowerShell из корня проекта. В macOS и Linux используйте `./gradlew` вместо `.\gradlew.bat`.

```powershell
.\gradlew.bat lwjgl3:run
.\gradlew.bat android:assembleDebug
.\gradlew.bat html:dist
```

- **Компьютер** — первая команда открывает окно игры.
- **Android** — APK появится в `android/build/outputs/apk/debug/`. Чтобы установить и запустить игру из Android Studio, выберите модуль `android` и подключённый телефон или эмулятор.
- **Браузер** — готовые файлы находятся в `html/build/dist/`. Раздайте весь каталог через HTTP-сервер. Для разработки используйте `.\gradlew.bat html:superDev` и откройте адрес из вывода Gradle.

## Где искать код

[BricksGame.java](core/src/main/java/ru/game100/bricks/BricksGame.java) содержит игровое поле, обработку мыши и касаний, движение мяча, столкновения и отрисовку. Модули `lwjgl3`, `android` и `html` запускают этот класс на своих платформах.
