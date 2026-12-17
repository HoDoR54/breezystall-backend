# Agent Development Log Entry

- **Date:** 2026-12-17
- **Feature / task:** Email platform-user sign-in credentials on user creation (frontend confirm dialog + backend HTML email)
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** When an admin creates a platform user, show a confirmation popup with the email/password, warn that credentials will be emailed, and send the new user a styled HTML email containing them.

## Requirements / acceptance criteria

- Reusable confirmation popup on the create-user page showing email + password and the "credentials will be emailed" notice.
- Backend directory for HTML email templates.
- Email contains the user's email and password plus explanatory text.
- Email should look like the frontend (login card: logo, card, accent CTA).

## Implementation decisions

- `EmailService` gained `sendHtmlEmail(to, subject, htmlBody, textBody)` plus a 5-arg overload accepting `Map<String, Resource> inlineImages` (content-ID keyed, referenced as `cid:key`); the 5-arg is a `default` method delegating to the 4-arg so `LoggingEmailService` needed no image support.
- `SmtpEmailService` now uses `MimeMessageHelper.setText(plain, html)` (multipart/alternative, Spring 6.2) and `addInline` for images; single private `send(...)` backs all three public methods.
- New `EmailTemplateRenderer` (`common/infrastructure/mail`) renders `mail/templates/<name>.html` from the classpath: `{{var}}` is HTML-escaped, `{{{var}}}` is raw (used for the pre-rendered sign-in CTA and could carry markup).
- `PlatformUserService.create(request)` delegates to `create(request, sendCredentialsEmail)`; the email send is wrapped in try/catch and only logged on failure — mail problems must not fail user creation. Login CTA URL comes from `APP_FRONTEND_URL` + `/login`; falls back to plain text when unset.
- `PlatformUserBootstrap` calls `create(request, false)` so the super-admin password from env is never emailed.
- Logo is the frontend's `logo-dark.png` (dark artwork for light backgrounds) copied to `src/main/resources/mail/images/` and embedded via CID — no dependency on `APP_FRONTEND_URL` serving the asset.
- Frontend: `ConfirmDialog` (`src/components/ConfirmDialog.tsx`) gained a `children` slot; `CreateUserPage` intercepts submit, stores form values, and confirms via `mutateAsync` (dialog shows its own pending state; on error the dialog closes and existing field-error mapping runs).

## Files / components affected

- Backend: `EmailService`, `SmtpEmailService`, `LoggingEmailService` (unchanged — default method), new `EmailTemplateRenderer`, `PlatformUserService`, `PlatformUserBootstrap`, new `src/main/resources/mail/templates/platform-user-credentials.html`, new `src/main/resources/mail/images/logo-dark.png`.
- Frontend: `src/components/ui/dialog.tsx` (new shadcn base-nova primitive), `src/components/ConfirmDialog.tsx`, `src/features/users/pages/CreateUserPage.tsx`.

## Database / migration changes

None.

## Permissions / security changes

None — same `platform_user:create` permission. Note: credentials now travel via email (plaintext by design of the feature) and via `LoggingEmailService` into app logs when SMTP is unconfigured.

## Verification performed

- `./mvnw compile` and `./mvnw test-compile` clean.
- `npm run build` (tsc + vite) clean; eslint clean on touched files.
- Not verified end-to-end: requires running backend + configured SMTP (or dev log fallback).

## Issues encountered

- shadcn CLI prompted to overwrite `button.tsx`; answered no, only `dialog.tsx` was added. Its `Button` import used a non-aliased `src/...` path — fixed to `@/components/ui/button`.
