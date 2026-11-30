# Changelog

All notable changes to JMT project will be documented in this file.

## 🧩 [v0.1.9] - 2026-11-29

# Added new
### Core:
- A quick search feature for utilities has been added. It is located in the top bar; clicking on it or pressing `Ctrl+K` opens a search showing all utilities.
- A wiki button has been added in the lower-right corner. Now you can view detailed information about a specific window, learn something useful, or see how to use a particular window.
- An **Info** button has been added to the settings panel. It displays the current version (lol, you can already see it in the bottom-right corner) and some information about the program, along with additional links.

# Fixed
### Core:
- Tray menu now looks normal, without large indents.
- Program launch at system startup for Windows is removed from beta. From previous update it works perfectly.
- The bugs described in issue #13 have been fixed.

### "Photo & Video" panel:
- The **Media Downloader** and **Image Tools** tabs have been restored to normal. Minor bugs have been fixed, and minor features have been added.

### "Text" panel:
- A completely new **Find & Replace** tab has been added. It allows you to find unwanted characters, data, or text in the text and replace them with whatever you want.

### "Time" panel:
- The **Daily Tracker** now includes the ability to measure food items in kg/lb, depending on the price listed in the product catalog ($ per kg/lb or $ per g/oz). For example, if apples cost 3 euros per kg, when you enter the weight in grams, the app will automatically calculate the price (with a margin of +/- 0.01 cents) and the calories.

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/compare/v0.1.8...v0.1.9

## 🧩 [0.1.8] - 2026-11-05

# Added
### Core:
- Full support for Russian and Ukrainian language has been added using the i18n system.
- The GuardLock system has been added. It prevents multiple instances of the program from running at the same time.

# Fixed
### Core:
- The components in the settings panel have been slightly adjusted.

### Utils panel:
- The Daily Tracker tab has been completely redesigned.

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/compare/v0.1.7...v0.1.8

## 🧩 [0.1.7] - 2026-09-20

# Added
### Core:
- Action logging has been added to all classes to facilitate debugging in case bugs occur.
- An advanced settings feature has been added.
  - The settings for auto-login when the app starts and for minimizing the app to the system tray upon exit have been moved there as well.
- A new logging system has been added. Now, each time the application starts, a separate `.txt` file will be created to log the current session.
  - If any errors occur, a notification will appear in the lower-right corner of the user’s screen indicating that a problem has occurred. Clicking on the notification will open the current session file, where you can see the error itself the [ERR] line as well as a link to create an issue on the GitHub page.

### Photo & Video panel:
- A test tab called “Uniquify” has been added to Image Tools. _(It's not working very well yet 😢)_

### Time:
- A new tab has been added - "Daily Tracker”. It lets you track calories, steps, and purchases all in one place.
- In Workflow - Overview, the ALL parameter was replaced with JavaMultiTool. This was because the ALL metric calculated the total time spent in all programs throughout the day, which didn't make any sense.

# Fixed
### Core:
- WinChooser has been updated to a more modern version.
- The “Skip Version” button now works correctly.
- Unused methods and exports were removed from all classes.
- Now you can zoom in on the avatar to adjust it to the correct size for different input image sizes.
- All components in the Settings Panel are now displayed in the same relative positions to one another.
- In Settings, the design of the menu item following the Change Password button has been updated to match the rest of the program.
- The registration/login window has been fixed. (#5)
- Now, when logging in manually again, all registered accounts specifically their passwords will be automatically hashed in the database.

### Utils panel:
- The UI in Password Generator has been updated.
- The UI in Network Tools has been slightly updated. (#11)
- When copying an RGB color, it is pasted into the clipboard without parentheses. Also, when selecting a color on the screen, the crosshair was slightly offset toward the center of the color, so now it’s easy to see which color will be selected when you copy it.

## What's Changed
* Fixed issue #8 by @georgiyasdemovich in https://github.com/ShiningPr1sm/JavaMultiTool/pull/9

## New Contributors
* @georgiyasdemovich made their first contribution in https://github.com/ShiningPr1sm/JavaMultiTool/pull/9

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/compare/v0.1.6...v0.1.7

## 🧩 [0.1.6] - 2026-07-26
### HOTFIX v0.1.6

- Fixed problem with user_data.db, when u can not login into account.
If u have this problem after 0.1.6 update, please reinstall program. All your data will be saved.
Make sure u not delete `%appdata%/ShiningPr1sm/JavaMultiTool` folder. It contain all data that program save as your info.

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/compare/v0.1.5...v0.1.6

## 🧩 [0.1.5] - 2026-07-24
# Added
### Core:
- The size of the app icon in the system tray and in the app window has been corrected. (#1)
- A button to delete the avatar has been added.
- 3 new achievements have been added.
- 17 new quotes have been added.

**Photo & Video Panel:** 
- Now, when downloading with YT-dlp/FFmpeg, a progress bar appears at the bottom left.
- Each downloaded file now has a unique timestamp.

**Utils Panel:**
- When you use the functions in the Network Tools Panel, they do not leave any traces in the command line.
- “Pick from Screen” now works correctly. A magnifying glass and a preview of the color to be copied have been added. The window now hides when you click the button and reappears once a color has been selected.
- You can now download the QR code, and the QR code decoder now works much better.

### Fixed
**Core:**
- [!] As noted in version 0.1.4, each user will now have their own directory where their files will be stored.
- Format `.exe` files from versions 0.1.2 -> 0.1.4 would not run because an incorrect main class was specified in the **jpackage** configuration. This has been fixed starting with version 0.1.5.

**Photo & Video Panel:**
- The link to download FFmpeg has been changed to a more stable one.

## What's Changed
* The output panel does not clear for next input. by @EmaniPreethika in https://github.com/ShiningPr1sm/JavaMultiTool/pull/6

## New Contributors
* @EmaniPreethika made their first contribution in https://github.com/ShiningPr1sm/JavaMultiTool/pull/6

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/compare/v0.1.4...v0.1.5

## 🧩 [0.1.4] - 2026-07-15
### HOTFIX v0.1.4

### Added
**Core:**
- Added a default profile icon for new users ([#4](https://github.com/ShiningPr1sm/JavaMultiTool/issues/4)). by @EmaniPreethika

### Fixed
**Core:**
- Fixed a bug where all users shared the same data. User data is now stored in separate `*.db` files (except `user_data.db`).
  If you're upgrading from an older version, your existing data will automatically transfer to the first account you log into.

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/compare/v0.1.3...v0.1.4

## 🧩 [0.1.3] - 2026-07-15 (Some issues with this tag were identified on GitHub, so it was removed)
### Added
**Core:**
- Additional device information has been added to the settings panel
- Now, you earn 20 XP each time you open the app (once per day). A small bonus :)
- Three new app themes have been added: "Calm Tech," "Night Energy," and "Blush Pink"
- The program no longer creates a new instance or refreshes the page every time you click on it if you're already on that page

**Photo & Video panel:**
- The "Image Tools" tab can now delete, save, or copy metadata extracted from photos
- Added a palette of the 10 dominant colors in a photo — tap to copy their HEX code
- Added ELA (Error Level Analysis) — highlights likely edited/inserted areas of a photo based on JPEG compression artifacts

**Time panel:**
- The "Workflow" tab has been redesigned. It now consists of 3 sections:
  - "Worklog" — manually create tasks and track time spent on them
  - Pomodoro timer — set a timer and focus on work, study, or other activities
  - "AppTracker" — automatically records time spent running specific programs of your choice. The tab now includes an editable list (delete or rename tracked apps)
  - "Overview" — remains almost the same
- Each tracked app now has its own assigned color, generated automatically via a hash function
- Renamed "BDay notifier" to "Birthday Tracker"
- "Birthday Tracker" tab redesigned to match Workflow's style — tab system, custom JTextFields, table view, etc.
- Birthdays are now automatically synced between the Edit tab and Overview tab

**New: Utils panel:**
- Added 4 new tools:
  - Color Picker & Converter — pick a color from the screen or enter one manually in RGB, HEX, or HSL
  - Password Generator — generate passwords in various formats and check their strength
  - QR Generator & Decoder — generate a QR code or decode an existing one
  - Network Tools — check your current IP, test if a website's port is open, ping a host, or look up WHOIS info

### Fixed
**Core:**
- All pop-up windows now match the app's design ([#2](https://github.com/ShiningPr1sm/JavaMultiTool/issues/2))

**Photo & Video panel:**
- Fixed video uploads not working correctly in the Media Downloader tab

**Time panel:**
- Fixed a bug where switching tabs would make a manually created task invisible

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/compare/v0.1.2...v0.1.3

## 🧩 [0.1.2] - 2026-07-11
### Added
- A bar displaying the current and latest version has been added to the bottom of the program, along with a button to open the GitHub project
- Added the `AppLogger` class across all program classes for more convenient debugging
- Added a quote display on the main page. You can now return to the main page by left-clicking the avatar in the top-left corner

### Fixed
- Fixed a bug where the notification counter above the bell icon would disappear
- Buttons in the settings panel are now consistently sized relative to other components
- The "Local IP" label in the settings panel now works correctly
- Navigating to the settings panel no longer triggers an animation
- Removed a slight lag when navigating to the achievements/settings panel
- Fixed `updateLastLoginDate` not being called during auto-login, which prevented the last login date from updating in settings
- Changed the date display format from "yyyy-MM-dd HH:mm:ss" to "HH:mm:ss / dd.MM.yyyy"
- Removed the old "original_dark" theme name, which could cause errors
- Centered the flying dots animation; connecting lines no longer overlap the dots and are now positioned below them

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/compare/v0.1.1...v0.1.2

## 🧩 [0.1.1] - 2026-07-08
### Added
- Added a notifications tab. For now, only birthdays are included — reminders are sent 7, 3, and 1 day in advance. This will become customizable in the future

### Changed
- Updated the program's title

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/compare/v0.1.0...v0.1.1

## 🧩 [0.1.0] - 2026-07-08
### 🎊 First release of JMT / JavaMultiTool!

JMT brings together the useful features scattered across various corners of the web — websites and apps — into one place. No ads, spam, or subscriptions.

### Added
- Video downloader
- App time tracker
- Birthday calendar
- Basic photo management tools

**Full Changelog**: https://github.com/ShiningPr1sm/JavaMultiTool/commits/v0.1.0
