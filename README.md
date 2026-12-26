# TVK Blood Donor Android project

This Android WebView project opens the existing live TVK Blood Donor website:

https://tvkitwingtiruchengode-glitch.github.io/tvk-blood-donor-app/

Package ID: `in.tvk.blooddonor`

## Build using only your Android phone

1. Upload the contents of this folder to a GitHub repository (or add these files to your existing app repository).
2. Ensure `.github/workflows/build-android.yml` is committed on the `main` branch.
3. Open the repository on GitHub in Chrome.
4. Open **Actions** and select **Build TVK Blood Donor Android**.
5. Tap **Run workflow** if it has not started automatically.
6. Wait for the green check mark.
7. Open the completed workflow run, scroll to **Artifacts**, and download `tvk-blood-donor-android-builds`.
8. Extract the ZIP on your phone. Install `app-debug.apk` to test the Android app.

## Important: Play Store publishing

The workflow also creates `app-release.aab`, but it is **unsigned**. Google Play will not accept an unsigned AAB. A release signing key must be created and kept safely, then Gradle signing must be configured using protected GitHub Actions secrets. Never commit a keystore, signing password, Supabase service-role key, or other secrets to GitHub.

Do not lose the release signing key. It is needed for future app updates. Google Play App Signing should be enabled when creating the Play listing.

## Before production release

- Test donor registration, emergency request submission, admin login, approval and WhatsApp links on a real Android phone.
- Publish a privacy policy that clearly explains collection and handling of donor names, blood groups, locations and phone numbers.
- Review Google Play User Data, Data safety, health-related and app functionality policies. A basic WebView wrapper may not be sufficient on its own; add useful Android-specific functionality and verify policy eligibility before paying for or submitting the listing.
- Use real contact details and an appropriate app description. Do not imply official government or medical-service endorsement.
- The app requires internet access. It does not guarantee donor availability or replace hospitals/blood banks.
