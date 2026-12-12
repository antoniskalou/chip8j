# chip8j

A terminal-based Chip8 Virtual Machine written in Java.

![demo.png](demo.png)

## Project Goal

The goal of the project was to produce a cross-platform, minimal, fast and fully Chip8 compliant virtual machine.

I primarily used this project to become familiar with JDK 25 and practice my profiling and optimization skills. Some of
the code in this project may be a little inelegant, but this is primarily in attempt to reduce memory allocations.

## Implementation

- Passes all the tests of [chip8-test-suite][3], including the [quirks test][4] for the original chip8 implementation.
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

If you are running a non UTF-8 compliant terminal, running into rendering issues, or just prefer plain ASCII, you can
use the `--ascii` flag.

```bash
java -jar chip8.jar --ascii <path or URL>
```

## Optimization

The first step to optimization is always profiling. The Java Flight Recorder was used to profile memory allocations
throughout the program.

It had detected two (expected) repeated memory allocations in the hot-paths of the program, `Cpu` (the CPU
implementation) and `Console` (the class responsible for rendering and receiving user
input).

Below are the primary issues and solutions with each affected component.

### Console

#### Investigation

Console was allocating a large amount of `byte[]` through `String` during its render phase (`Console::render`). This
runs in the tight loop of the main program, so allocations here were generating large amounts of garbage.

The issue was narrowed down to this:

```java
private final StringBuilder outputBuffer =
        new StringBuilder(Screen.SIZE + Screen.HEIGHT);

public void render(Screen screen) {
    outputBuffer.setLength(0);

    // append a bunch of characters to sb
    // ...

    terminal.writer().print(CONSOLE_HOME);
    terminal.writer().print(outputBuffer);
    terminal.writer().print("\nPress ESC to quit");
    terminal.flush();
}
```

At first glance, this seems fine. We're allocating the StringBuilder once, and initializing it with a constant known
size to remove allocations. We then "reset" the buffer by calling `outputBuffer.setLength(0)`, which just allows us to
overwrite the previous buffer (again, without allocations).

The profiler pointed us towards `terminal.writer().print(outbutBuffer)`, strings (and subsequently `byte[]`) are being
generated, used once, and discarded. An investigation into the implementation reveals:

```java
// java.io.PrintWriter

public void print(Object obj) {
    write(String.valueOf(obj));
}
```

There is no specific implementation of `print` that accepts a `StringBuilder`, so `String.valueOf(obj)` gets called,
which basically calls `outputBuffer.toString()`, which proceeds to generate the large string that promptly gets
discarded.

#### Solution

The obvious solution is to avoid the use of `StringBuilder::toString` and stream the data directly in to the
`PrintWriter`.

```java
private final char[] outputBuffer = new char[Screen.SIZE + Screen.HEIGHT];

public void render(Screen screen) {
    final char sprite = asciiOnly ? '#' : '█';

    int pos = 0;
    for (int i = 0; i < screen.size(); i++) {
        outputBuffer[pos++] = screen.pixelAt(i) ? sprite : ' ';

        // omitted...
    }

    terminal.writer().print(CONSOLE_HOME);
    terminal.writer().write(outputBuffer, 0, pos);
    terminal.writer().print("\nPress ESC to quit");
    terminal.flush();
}
```

The profile confirms that this removes allocations completely.

### CPU

TODO

## License

This project is licensed under the GNU Affero General Public License v3.0 or
later (AGPL-3.0-or-later). See the [LICENSE](LICENSE) file for the full
license text.

[1]: https://blessed.readthedocs.io/en/latest/keyboard_kitty.html
[2]: https://github.com/kripod/chip8-roms/
[3]: https://github.com/Timendus/chip8-test-suite
[4]: https://github.com/Timendus/chip8-test-suite#the-test
[5]: https://github.com/antoniskalou/chip8j/releases/latest