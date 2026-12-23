# DraconicMinus-TFRU

TFRU-oriented DraconicMinus fork.

## Fork focus
This fork appears to focus on rendering cleanup, GUI correctness, crash reduction, localization, and making the project build and publish cleanly for the local toolchain.

## Notable changes
- Reworked rendering, including a move back to "normal" rendering and later visual polish with more elaborate render effects.
- Fixed GUI-specific issues such as rendering bugs and the start button only working in dimension 0.
- Improved robustness with server-side crash fixes and additional general bugfix cleanup.
- Switched energy fields to `Long` so recipes above `int` energy limits are supported.
- Added and updated localization resources, including Chinese and English language file work.
- Removed unnecessary libraries and added build / Maven publication metadata.

## Build / publish notes
- Root build metadata shows this project is configured for Gradle builds and Maven publication.
- Recent history explicitly mentions making the fork buildable and adding publish information.
- No attempt is made here to re-document upstream mod behavior; this file only summarizes fork-specific work.
