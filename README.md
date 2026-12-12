<p align="center">
<img src="branding/starlight.svg" alt="Starlight logo" width="18%"/>
</p>

<h1 align="center">Starlight</h1>
<p align="center">A Minecraft Fabric utility mod for anarchy servers. A remixed fork of <a href="https://github.com/MeteorDevelopment/meteor-client">Meteor Client</a>.</p>

<div align="center">
    <img src="https://img.shields.io/github/last-commit/or8it-dev/starlight-client" alt="GitHub last commit"/>
    <img src="https://img.shields.io/github/commit-activity/w/or8it-dev/starlight-client" alt="GitHub commit activity"/>
    <img src="https://img.shields.io/github/languages/code-size/or8it-dev/starlight-client" alt="GitHub code size in bytes"/>
</div>

## Usage

### Building
- Install JDK 25
- Clone this repository
- Run `./gradlew build`
- The jar is written to `build/libs/`

### Installation
1. Install [Fabric Loader](https://fabricmc.net/use/) for the Minecraft version in `gradle/libs.versions.toml`.
2. Put the Starlight jar in your `mods` folder.
3. Remove Meteor Client if you have it. The two cannot run together.

Starlight's mod ID is `starlight`. It also declares that it provides `meteor-client` and keeps Meteor's config folder, so Meteor addons and your existing settings still work.

## Contributions
- Keep the license header on all Java source files.
- Add IDE and system files to `.gitignore` instead of committing them.
- Match the style of the existing code and favour readability over compactness.

## Bugs and suggestions
Use the [issue tracker](https://github.com/or8it-dev/starlight-client/issues).

## Credits
Starlight is a modified version of [Meteor Client](https://github.com/MeteorDevelopment/meteor-client) by MineGame159, squidoodly, seasnail and contributors. Modified from December 2026.

[Cabaletta](https://github.com/cabaletta) and [WagYourTail](https://github.com/wagyourtail) for [Baritone](https://github.com/cabaletta/baritone)  
The [Fabric Team](https://github.com/FabricMC) for [Fabric](https://github.com/FabricMC/fabric-loader) and [Yarn](https://github.com/FabricMC/yarn)

## Licensing
This project is licensed under the [GNU General Public License v3.0](https://www.gnu.org/licenses/gpl-3.0.en.html), the same as Meteor Client. If you use any of this code, you must publish your source under the same license and tell your users where the code came from.
