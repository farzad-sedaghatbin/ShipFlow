# Public Share Links

A share link lets someone without an account read one pitch, hill chart or roadmap. Only administrators and managers can create them.

## Create a link

1. Open a pitch, a pitch's hill chart, or the roadmap of one project.
2. Press **Share**.
3. Choose when the link expires (7, 30 or 90 days, or never) and press **Create link**.
4. Copy the link straight away. ShipFlow does not keep it, so it cannot be shown again. If you lose it, create a new one.

## What the reader sees

- **Pitch:** title, status, appetite, the shaping text (description, problem, solution, rabbit holes, risks, no-gos) and scope progress.
- **Hill chart:** title, status, appetite and scope progress.
- **Roadmap:** the project's epics with their dates, and the titles and statuses of their pitches.

Never shown: people, comments, attachments, work logs or task descriptions. Read what you wrote in the pitch before sharing it, because anyone who has the link can read it. Images stored as ShipFlow attachments do not load for outside readers.

## Switch a link off

Open **Share** again and press **Switch off** next to the link. It stops working at once. A link also stops working if the pitch is deleted or the project is archived.

## Turn sharing off for the whole server

Set the environment variable `PUBLIC_SHARING_ENABLED=false`. No new links can be created and existing ones stop working.
