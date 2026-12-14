# راهنمای Liqueed Auto-Patch v0.2.3

این بسته سه تغییر را با GitHub Actions اعمال می‌کند:

1. تغییر `actions/setup-java` به نسخه 6، `android-actions/setup-android` به نسخه 4 و `gradle/actions/setup-gradle` به نسخه 6 در Workflow اصلی Android CI.
2. اصلاح import مربوط به `Modifier.graphicsLayer` در `LiquidGlassButton.kt`؛ مسیر درست در Jetpack Compose برابر `androidx.compose.ui.graphics.graphicsLayer` است.
3. بهبود Workflow اعمال پچ تا در اجرای دستی، اگر فیلد `patch_file` خالی باشد، جدیدترین فایل `.patch` داخل پوشه `.patches/` را خودکار انتخاب کند.

## روش اجرا

1. فایل `.patches/ci-v0.2.3.patch` را در همین مسیر مخزن بارگذاری و Commit کنید.
2. از تب Actions، Workflow با نام `Apply repository patch` را با `Run workflow` اجرا کنید.
3. فیلد `Patch file` را خالی بگذارید تا جدیدترین پچ انتخاب شود؛ یا مسیر `.patches/ci-v0.2.3.patch` را وارد کنید.
4. Workflow پچ را بررسی و اعمال می‌کند، سپس Build و Unit Test را اجرا می‌کند. فقط در صورت موفقیت همهٔ مراحل، تغییرات را Commit و Push می‌کند.

مجوز `Settings > Actions > General > Workflow permissions > Read and write permissions` باید فعال باشد.

## نکتهٔ مهم

اگر Build باز هم شکست بخورد، هیچ Commit نهایی انجام نمی‌شود. گزارش کامل در همان اجرای GitHub Actions قابل مشاهده است.
