# CLAUDE.md

Калькулятор времени ожидания для игры Cell to Singularity. Владелец открывает его в Chrome на Samsung Fold 7, в верхней половине разделённого экрана (под ним игра), поэтому окно широкое (~880px), но низкое (~260–400px).

## Структура

- `index.html` — всё приложение: разметка, CSS и JS в одном файле, без зависимостей и сборки. Шрифты IBM Plex грузятся с Google Fonts.
- `manifest.webmanifest`, `icons/*.png`, `favicon.svg` — установка как PWA. PNG-иконки нарисованы скриптом, повторяют `favicon.svg`.
- Деплой: GitHub Pages из `main`, корень. https://sergeybrenko.github.io/cell-to-singularity-calculator/

## Договорённости

- Дизайн строгий: никаких скруглений (`border-radius: 0` глобально), линии 1px, тёмная тема. У каждой вкладки свой акцентный цвет (`--tc`).
- Текстовых `<input>` нет специально: поля — это кнопки, ввод идёт с экранной клавиатуры (`.pad`). Так не появляются ни системная клавиатура, ни панель автозаполнения Chrome. Не возвращать `<input>`.
- Вёрстка: при ширине ≥600px клавиатура справа. Отдельные правила для низких окон (`max-height: 380px` / `280px`). Кнопки ±10 и подсказки скрываются через container query на `.fields`.
- Проверять вёрстку минимум на 880×330, 880×260, 360×740.

## Данные (localStorage)

- `cts.v3.tab.<evo|tech|dino|cosmo|event>`: `{rateM, rateE, targetM, targetE, haveM, haveE, boost, startedAt}`. Значения полей хранятся строками, как введены. `startedAt` — время последнего изменения, от него идёт обратный отсчёт.
- `cts.v3.active`, `cts.v3.field` — выбранные вкладка и поле.
- `cts.v3.migrated` — однократный перенос из старой версии (`waitTimeCalculator.v2.*`: main → evo и tech, valley → dino, space → cosmo, event → event).
