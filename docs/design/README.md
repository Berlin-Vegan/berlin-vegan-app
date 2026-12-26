# Design reference

Exported from Google Stitch on 2026-12-26. The screens show the intended look.
They are not a specification: names, numbers and ratings in them are partly
invented. [The concept](../concept.md) lists what changes for the app.

| Screen | Image | HTML |
|---|---|---|
| Home | [home.png](screens/home.png) | [home.html](html/home.html) |
| Map, dark dots | [map-dots-dark.png](screens/map-dots-dark.png) | [map-dots-dark.html](html/map-dots-dark.html) |
| Map, green dots | [map-dots-green.png](screens/map-dots-green.png) | [map-dots-green.html](html/map-dots-green.html) |
| Map, teardrop pins | [map-teardrop-pins.png](screens/map-teardrop-pins.png) | [map-teardrop-pins.html](html/map-teardrop-pins.html) |
| Events, list | [events-list.png](screens/events-list.png) | [events-list.html](html/events-list.html) |
| Events, month | [events-month.png](screens/events-month.png) | [events-month.html](html/events-month.html) |
| Events, month with subscription | [events-month-subscribe.png](screens/events-month-subscribe.png) | [events-month-subscribe.html](html/events-month-subscribe.html) |

The HTML files hold the exact colors, type sizes and spacing in their
`tailwind.config` block. The sample photos they reference are not included, so
images are missing when you open them in a browser. They also load Tailwind and
fonts from the internet.
