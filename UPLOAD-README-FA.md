# راهنمای اعمال به‌روزرسانی Liqueed 0.2.0

این فایل ZIP فقط شامل فایل‌های جدید و فایل‌هایی است که باید جایگزین شوند؛ کل پروژه نیست.

## روش اعمال

1. ZIP را از حالت فشرده خارج کن.
2. وارد پوشه `Liqueed-v0.2-update` شو.
3. محتویات داخل آن را در ریشهٔ مخزن `Magickamy/Liqueed` بارگذاری کن.
4. اگر GitHub پرسید فایل‌های هم‌نام جایگزین شوند، گزینهٔ جایگزینی را انتخاب کن.
5. پوشه‌ها باید دقیقاً در ریشهٔ مخزن قرار بگیرند؛ نباید یک پوشهٔ اضافی به نام `Liqueed-v0.2-update` داخل مخزن ساخته شود.
6. همهٔ تغییرات را با پیام زیر Commit کن:

`feat: improve glass renderer and add Android CI`

## فایل‌های جایگزین‌شونده

- `README.md`
- `CHANGELOG.md`
- `gradle.properties`
- `liquidglass/src/main/java/com/kamyab/liquidglass/core/LiquidGlassSurface.kt`
- `liquidglass/src/main/java/com/kamyab/liquidglass/theme/LiquidGlassTokens.kt`
- `liquidglass/src/main/java/com/kamyab/liquidglass/components/LiquidGlassButton.kt`
- `sample/src/main/java/com/kamyab/liquidglasssample/MainActivity.kt`

## فایل جدید

- `.github/workflows/android.yml`

پس از Commit، به تب **Actions** مخزن برو. اجرای workflow با نام **Android CI** باید شروع شود. موفقیت Build و تست‌ها را فقط پس از سبز شدن این اجرا تأیید می‌کنیم.

این نسخه هنوز موتور انکسار واقعی یا Backdrop Blur سراسری ندارد؛ این به‌روزرسانی روی پایداری رندر فعلی، رفتار دکمه، نمونهٔ نمایشی و CI تمرکز دارد.
