# Web preview

The web preview is for testers without an Android phone. It is a folder of static files for Apache on the server of
`www.berlin-vegan.de`. It has no password: only people who know the address find it.

## On this computer

It needs the same setup as the [Android app](android.md#requirements).

| Task | Command |
|---|---|
| Start the web preview on <http://localhost:8080> | `make web` |
| Run the unit tests in the browser | `make web-test` |

The browser shows the app at the size of a phone, see the [concept](concept.md#later-web-version). `make web` runs until
you stop it with Ctrl+C. `make web-test` needs Chrome, or another Chromium with its path in `CHROME_BIN`.

## Build for the server

```bash
make web-package
```

This writes `composeApp/build/berlin-vegan-web.tar.gz`. Copy the file to the server.

## Install or update

Choose a long, random folder name, for example with `openssl rand -hex 16`. Then run on the server, with your own names:

```bash
mkdir -p /var/www/html/FOLDER
tar -xzf berlin-vegan-web.tar.gz -C /var/www/html/FOLDER
/var/www/html/FOLDER/update-calendars.sh
```

An update uses the same commands. The calendars stay.

## Update the events

Run `update-calendars.sh` again whenever the events should be new. The app shows the events of the last run, and changes
in the calendar since then are missing. If a download fails, the old copy stays. The script needs `bash`, `curl` and
`awk`, and the user who runs it must be allowed to write to the folder.

## Keep the address secret

- Do not link the folder and do not name it in `robots.txt`, because everybody can read that file.
- Apache must not list the folder above. Open its address in a browser to check this.
- The page tells search engines not to list it.

## Settings of Apache

The package contains a `.htaccess`. Apache only reads it if `AllowOverride` is on for the folder. Without it the preview
also works, but the first visit loads 20 MB instead of 8 MB. It uses the modules `deflate`, `filter` and `headers`.

The app asks the same server for `/app/data`, `/wp-json` and `/wp-content`, so it only works on the server of the
website.
