# Opening Adeel PDF to All Email Domains

By default, Adeel PDF restricts sign-in to `@student.uol.edu.pk` (or domains configured via Firebase Remote Config).

To open the app to any verified email domain without updating the app binary:
1. Open the Firebase Console for your project.
2. Navigate to **Remote Config**.
3. Create or update the parameter:
   - **Key**: `allowed_email_domains`
   - **Value**: (leave empty `""` or set to `""`)
4. Publish changes.
5. Once empty, `AllowedDomainsProvider` permits any verified email address.
