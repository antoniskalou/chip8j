# chip8j

A terminal-based Chip8 Virtual Machine written in Java.

![demo.png](demo.png)

## Project Goal

The goal of the project was to produce a cross-platform, minimal, fast and
fully Chip8 compliant virtual machine.

I primarily used this project to become familiar with JDK 25 and practice my
profiling and optimization skills. Some of the code in this project may be
a little inelegant, but this is primarily in attempt to reduce memory allocations.

## Implementation

- Passes all the tests of [chip8-test-suite][3], including the [quirks test][4]
  for the original chip8 implementation.
- Does not use a rendering window, only terminal output.
- SUPER-CHIP and XO-CHIP are not supported.

## Requirements

- Java 25
- A [kitty protocol][1] compatible terminal

## Downloads

See the [Releases][5] page for downloads.

## Usage

Simply call the JAR with either a filepath or a URL pointing to a ROM.

```bash
java -jar chip8.jar <path or URL>
```

For example, to play Breakout from the amazing [chip8-roms][2] repository:

```bash
java -jar chip8.jar 'https://github.com/kripod/chip8-roms/raw/refs/heads/master/games/Breakout%20(Brix%20hack)%20%5BDavid%20Winter,%201997%5D.ch8'
```

If you are running a non UTF-8 compliant terminal, running into rendering issues,
or just prefer plain ASCII, you can use the `--ascii` flag.

```bash
java -jar chip8.jar --ascii <path or URL>
```

## License

This project is licensed under the GNU Affero General Public License v3.0 or
later (AGPL-3.0-or-later). See the [LICENSE](LICENSE) file for the full
license text.

[1]: https://blessed.readthedocs.io/en/latest/keyboard_kitty.html
[2]: https://github.com/kripod/chip8-roms/
[3]: https://github.com/Timendus/chip8-test-suite
[4]: https://github.com/Timendus/chip8-test-suite#the-test
[5]: https://github.com/antoniskalou/chip8j/releases/latest