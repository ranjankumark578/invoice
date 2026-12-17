# Invoice, Estimate & Receipt (offline-first)
## Repository layout
```
.github/workflows/build.yml   CI: APK + AAB + MSIX artifacts
web/index.html                the whole app: markup, CSS, and JS sections (/* === calc|store|pdf|billing|einvoice|app === */)
android/                      build.gradle, settings.gradle, src/{AndroidManifest.xml, MainActivity.kt}
windows/                      App.csproj, Package.appxmanifest, App.xaml, App.xaml.cs, Assets/ (3 icons)
LICENSE  README.md
```
Android and Windows both package `web/`. Edit JS inside the marked sections of `web/index.html`.
Run locally: `python3 -m http.server -d web`, open the URL. In a plain browser billing is **Local Preview (non-production)**.
## Data & privacy
Business, client and document data live only in on-device localStorage. No servers. The only network use is the store billing check by Google Play / Microsoft Store. Keep Play Data Safety and Store privacy forms consistent with this.
## Google Play
Create subscriptions `pro_monthly`, `pro_annual` with base plans and a 3-day free-trial offer. Use BillingClient 8+ (see `android/src/MainActivity.kt`); acknowledge purchases within 3 days. Sign the release with your upload key.
## Microsoft Store
Create subscription add-ons (same IDs), pass their Store IDs to `requestPurchase`. Package MSIX and associate it with your Store app.
## Licenses
App code MIT; no third-party runtime libs. Audit Gradle/NuGet deps before release (`./gradlew dependencies`, `dotnet list package`).
## Features
Estimates, invoices, receipts; one-tap Estimate→Invoice, Invoice→Receipt, copy; 3 templates; country presets (India GST, UK VAT, Canada GST/HST, Germany USt, France TVA) that set currency, tax name, default rate and Tax ID line (rates are editable defaults: verify local rules); currency, number and date formats; payment methods; status tracking; recurring documents (generated on app launch); expenses; income/outstanding/overdue reports; PNG image export; email via mailto; contact picker where the platform supports it (not in Android WebView or WebView2, so type details there).
Also: SMS/WhatsApp/email sharing with an editable message template, client detail pages, item numbers on lines, Mark paid. Not possible without a server (and so not included): alerts when a customer opens an invoice.
Quick create: one screen (type, client, item + price, Create) with 8 industry presets, 7 document types, repeat-last-for-client and auto-saved items.
## Regional support
Presets for US, UK, Ireland, Canada (GST/HST and Quebec GST+QST), Australia, New Zealand, Germany, France, Netherlands, Spain, Italy, Sweden, Switzerland, Japan, Singapore, India: currency, tax name and default rate, tax-ID label, date/number format, A4 or Letter, "Tax Invoice" title where customary, footer note. Also: bill-to address and customer tax ID, supply date, per-rate tax summary, tax-exempt/zero-rated and reverse-charge treatment, second tax, per-document currency (whole-unit rounding for JPY), Erase-all-data.
Rates: checked in Dec 2026 against public sources: standard rates for AT, BE, DE, DK, FI, SE, NL; reduced rates for DE, AT, BE, FI, FR (5.5), ES (10), NL (9). US state base rates for 25 states + DC (state level only; California's 7.25% includes its mandatory local part; other US states: enter your rate). NOT independently checked: IE, IT, FR/ES standard rates, UK, CA, AU, NZ, JP, SG, CH, IN: confirm these. Add your own named rates under Business > "My tax rates".
Document languages: English, German, French, Spanish, Italian, Dutch, Swedish, Japanese (printed labels only; the app screens stay English). Have a native speaker review before publishing.
E-invoice: export UBL 2.1 XML (Peppol BIS Billing 3.0 / XRechnung 3.0 UBL) for invoices and credit notes. Requires exclusive tax, line-level discounts only, and the seller/buyer fields under Business and each client. Structure and arithmetic are tested, but it is NOT validated against the official schematron: run the file through a validator (KoSIT, Peppol) before sending. Factur-X/ZUGFeRD (PDF/A-3 + CII) is not included.
Tax summary: tax collected by rate minus tax paid on expenses for a date range, with CSV. A worksheet only; the app does not file returns (HMRC MTD, IRS, ATO etc. need registered software with government API credentials).
Store listing needs a privacy-policy URL and subscription terms in-app and on the listing.
## Tax rates, internet use and accuracy
Tax rates can be typed manually (Tax rates screen: any name and rate, decimal comma accepted); presets are only starting points.
Internet is used only for: store billing checks; an optional ECB exchange-rate lookup you start from a document (api.frankfurter.dev v1, sends two currency codes and the invoice date); links you open (official rate pages). Documents and client data are never uploaded. Android needs INTERNET permission, Windows the internetClient capability (both included). If a lookup fails, type the rate manually.
Accuracy rules: integer minor-unit math; tax per rate group (matches e-invoice); local-date handling; decimal-comma input; user text escaped on screen and images validated; backups shape-checked; foreign-currency documents need an exchange rate to appear in reports and show tax in home currency.
## Build & signing
Android: `cd android && gradle assembleRelease`; sign with your upload key (Play App Signing) before upload. Windows: `msbuild windows/App.csproj /restore`; replace Identity/Publisher in `Package.appxmanifest` with values from Partner Center and add `Assets\*.png` logos. Actions artifacts are unsigned.
## Privacy checklist
Re-check Play Data Safety and Store privacy answers whenever a library or network call is added.
## Status
Native wrappers and workflow are unverified (not built in CI here): expect first-run fixes (package versions, logo assets, Windows Store association). The Windows `StoreContext` host-object path needs testing on a packaged build.
