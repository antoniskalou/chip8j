# chip8j

A terminal-based Chip8 [Virtual Machine](#virtual-machine) and [assembler](#assembler) written in Java.

![demo.png](demo.png)

## Project Goal

The goal of the project was to produce a cross-platform, minimal, fast and fully Chip8 compliant virtual machine.

I primarily used this project to become familiar with JDK 25 and practice my [profiling and optimization](#optimization)
skills. Some of the code in this project may be a little inelegant, but this is primarily in attempt to reduce memory
allocations.

I then ended up also implementing an [assembler](#assembler) just for fun, this also allowed me to experiment with
Java's error handling techniques and make extensive use of records and sealed interfaces.

## Implementation

- Passes all the tests of [chip8-test-suite][3], including the [quirks test][4] for the original chip8 implementation.
- Does not use a rendering window, only terminal output.
- SUPER-CHIP and XO-CHIP are not supported.

## Requirements

- Java 25
- A [kitty protocol][1] compatible terminal (for the VM)

## Downloads

See the [Releases][5] page for downloads.

## Virtual Machine

### Usage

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

### Tuning GC & memory usage

I like to run this program with the SerialGC and a limited amount of heap space.

```bash
java -XX:+UseSerialGC -Xms32M -Xmx128M -jar chip8.jar <path or URL>
```

## Assembler

### Usage

An assembler is included with the program and can be used with the `-s|--assemble` option. The `-o|--output` option must
be provided, which is a path to write the chip8 ROM to.

```bash
java -jar chip8.jar -s examples/simple.asm8 -o simple.ch8
```

### Syntax

You can see examples of various ROM's in the [examples](examples/) directory, or if you're interested in the
nitty-gritty details you can check the test cases in [Opcodes](src/test/java/com/antoniskalou/chip8/asm/Opcodes.java).

The assembler comes with support for labels, data blocks, constant definitions, and importing from other source files.
Below is a listing of all directives and instructions.

```assembly
; comments are with ;

label:
    ; commands (no parameters)
    cls
    ret

    ; control flow
    jp 0x200
    call label ; anywhere an address is used, we can use a label instead

    ; conditional skips
    se v1 10
    sne v1 0xA ; anywhere a number is used, hex & decimal are allowed
    se v1 v2
    sne v1 v2

    ; register operations
    ld v1 10
    add v1 10
    add v1 v2
    ld v1 v2
    or v1 v2
    and v1 v2
    xor v1 v2
    sub v1 v2  ; v2 - v1
    subn v1 v2 ; v1 - v2
    shr v1 
    shl v1

    ; index register and jumps
    ld i 0xDAD ; accepts 12-bits
    jp v0 0x200
    add i v1

    ; random number and grahics
    rand v1 31
    draw v1 v2 15

    ; keyboard
    skp v1  ; skip if pressed
    sknp v2 ; skip if not pressed

    ; timers and input
    ld v1 delay
    ld v1 key
    ld delay v1
    ld sound v1

    ; memory and fonts
    font v1
    bcd v1
    ld [i] v1
    ld v1 [i]

; a data block
data:
    .bytes 0x00 0xFF
    
; include contents of another assembly file into this one
.include my_lib.asm8
```

### Includes

#### Usage

You can include another assembly file into your main program by using the `.include` directive. This imports the given
file, line by line, into your program.

For example:

```assembly
; lib.asm8
.define POS_X 10
.define POS_Y 20

sprite: .bytes 0xFF 0x00

draw:
    ld v0 POS_X
    ld v1 POS_Y
    draw v0 v1 1
    ret
    
; main.asm8
start:
    cls
    ld i sprite
    call draw
    jp start
    
.include lib.asm8
```

This will compile and run just fine, as you'd expect:

```bash
$ java -jar chip8.jar -s main.asm8 -o main.ch8
$ java -jar chip8.jar main.ch8
# happy times
```

Note that the include directive pulls the import wherever it is placed, so if we had put it at the top of the file like
so:

```assembly
; main.asm8
; compiles, but crashes instantly; invalid opcode 0xFF00
.include lib.asm8

start:
    cls
    ld i sprite
    call draw
    jp start
```

```bash
$ java -jar chip8.jar -s main.asm8 -o main.ch8
$ java -jar chip8.jar main.ch8
Exception in thread "main" com.antoniskalou.chip8.vm.VmException: Invalid opcode: 0xFF00
# ...
```

This fails because it attempts to execute the data block in `lib.asm8` first, as it is the first outputted opcode that
the VM encounters.

#### Paths

By default `.include` will only look for files relative to the current working directory of the assembler. It will not
recurse any directories or in any way try and resolve the paths, what you give it is what you get.

```bash
$ ls -l
main.asm8
src/
$ cat main.asm8
.include src/my_include.asm8
$ java -jar chip8.jar -s main.asm8 -o main.ch8
$ # works fine
$ cd src
$ java -jar chip8.jar -s ../main.asm8 -o main.ch8
Exception in thread "main" com.antoniskalou.chip8.asm.AssemblyException: ../main.asm8 [line 1]: my_include.asm8
        .include my_include.asm8
        at com.antoniskalou.chip8.asm.preprocessor.Preprocessor.process(Preprocessor.java:28)
        at com.antoniskalou.chip8.asm.Assembler.assemble(Assembler.java:17)
        at com.antoniskalou.chip8.Main.assemble(Main.java:31)
        at com.antoniskalou.chip8.Main.main(Main.java:18)
Caused by: java.nio.file.NoSuchFileException: my_include.asm8 # can't find it
# ...
```

You can specify include paths with the `-I` flag, which works similarly to GCC and other C compilers. For example:

```bash
$ ls -l
main.asm8
src/
$ cat main.asm8
.include my_include.asm8 ; note the lack of src/ prefix
$ java -jar chip8.jar -Isrc -s main.asm8 -o main.ch8
$ # works!
```

The `-I` flag can be repeated as many times as needed.

**Note: if you provide the -I flag, the current directory (i.e. `./`) will no longer be checked for files. If you want
the current path to be included, you have to add it to the `-I` flags (e.g. `-I. -Isrc`).**

## Disassembler

The program also ships with a very basic disassembler. It doesn't generate labels or attempt to figure out addresses or
jump points in any way, it merely spits what it sees line by line. However, the disassembler does guarantee that
whatever it produces can be recompiled with the assembler.

For example, this program contains a data block:

```assembly
; program.asm8
loop: jp loop
.bytes 0xff
.bytes 0xff
.bytes 0x00 0xe0 ; same as the CLS instruction
```

Attempting to disassemble this program will produce:

```bash
$ java -jar chip8.java -d program.ch8 -o program.asm8
$ cat ./program.asm8
jp 0x200
.bytes 0xff
.bytes 0xff
cls
```

Note how the last instruction is `cls`, even though in our original program we used a `.bytes` directive. The
disassembler doesn't understand the structure of the program it's disassembling (as this information isn't really
available), so when it sees an instruction it doesn't understand it just emits it as a `.bytes` directive.

The idea is, the disassembler is useful enough in trying to reconstruct programs, but it isn't entirely accurate. This
isn't particularly an issue, as the assembler is still able to reconstruct the program regardless.

## Optimization

**Note: Some of the code below is outdated, things have changed a bit since I wrote it, but the concepts apply
regardless.**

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

#### Investigation

The profiler also reported repeated allocations in `Cpu`, particularly in `Cpu::decode`, the method responsible for
decoding instructions from the `Cpu` and passing them to `execute`.

This was easy to figure out, we're calling this in a tight loop and its allocating an `Instruction` on each call:

```java
// Main.java
public static void main(String[] args) {
    // code simplified for demonstration...
    while (true) {
        // tight loop within a tight loop
        for (int i = 0; i < CYCLES_PER_REFRESH; i++) {
            cpu.tick();
        }
    }
}

// Cpu.java
public void tick() {
    execute(decode(fetch()));
}

private Instruction decode(int opcode) {
    // omitted...

    return new Instruction(
            operation,
            x,
            y,
            operand
    );
}
```

When the system was prototyped, this use of a record was deemed as acceptable, since it improved code clarity, but since
we want to reduce memory usage as much as possible, we're forced to make our code less clean and more "what the computer
wants".

The simplest "fix" is to "cache" `Instruction` and only allocate it once on class initialization:

```java
private final Instruction currentInstruction = new Instruction();

private void decode(int opcode) {
    // omitted...

    currentInstruction.operation = operation;
    currentInstruction.x = x;
    currentInstruction.y = y;
    currentInstruction.n = operand;
}
```

Now the callers of decode still get an `Instruction` to work with, so I don't have to change the rest of the API, but I
also avoid the allocation (while slightly making the code worse by introducing class-wide mutation).

### ByteUtil

`ByteUtil` was a collection of utils for dealing with bytes, particularly for dealing with nibbles and u8/u16 values. As
above, this was a handy API, but it also made unnecessary allocations.

#### Investigation

```java
// ByteUtil.java
public static int[] u16ToNibbles(int value) {
    return new int[]{
            (value >>> 12) & 0xF,
            (value >>> 8) & 0xF,
            (value >>> 4) & 0xF,
            value & 0xF,
    };
}

public static OverflowResult u8OverflowingAdd(int x, int y) {
    // omitted...
}

public record OverflowResult(int value, boolean overflowed) {
}

// Cpu.java
private void decode(int opcode) {
    // allocates a new array
    int[] n = ByteUtil.u16ToNibbles(opcode);
    final int x = n[1];
    final int y = n[2];
    final int z = n[3];

    // ...
}

private void execute(Instruction inst) {
    // ...

    switch (inst.operation) {
        case ADD_VX_TO_VY -> {
            // allocates and throws away on each call
            var result = ByteUtil.u8OverflowingAdd(v[x], v[y]);
            v[x] = result.value();
            v[0xF] = result.overflowed() ? 1 : 0;
        }
        // ...
    }

    // ...
}
```

#### Solution

The solution here is rather simple, just inline the calls and remove the need for intermediate objects. This should be
familiar by now,
make the code worse for better performance.

```java
private void decode(int opcode) {
    final int type = opcode >>> 12;
    final int x = (opcode >>> 8) & 0xF;
    final int y = (opcode >>> 4) & 0xF;
    final int z = opcode & 0xF;

    // ...
}

private void execute(Instruction inst) {
    // ...

    switch (inst.operation) {
        case ADD_VX_TO_VY -> {
            int sum = v[x] + v[y];
            v[x] = sum & 0xFF;
            v[0xF] = sum > 0xFF ? 1 : 0;
        }
        // ...
    }

    // ...
}
```

### Buzzer

This is a slightly different form of profiling/optimization, as it's concerned with CPU usage rather than memory
allocations, but similar principles apply.

#### Investigation

While investigating the above memory issues, I noticed the CPU usage was rather high for what we were doing (averaging ~
13%). This was due to the audio thread (for the `Buzzer`) running continuously, even when no audio was being played.

The issue was originating in the `buzzer-audio` thread, specifically `Buzzer::play`.

```java
// runs on buzzer-audio thread
private void play() {
    line.start();

    byte[] buffer = new byte[512];
    // keeps running with no pause...
    while (running) {
        if (playing) {
            for (int i = 0; i < buffer.length; i++) {
                buffer[i] = (byte) ((i % 100 < 50) ? 100 : -100);
            }

            line.write(buffer, 0, buffer.length);
        } else {
            line.flush();
        }
    }

    line.stop();
    line.close();
}
```

The loop above keeps running without pausing, filling the line buffer with audio, even when there is currently nothing
playing.

You might be thinking, "just add a `Thread.sleep` and you're good". That won't work because:

1. The audio thread needs to be low-latency, the caller can not wait even a millisecond before playback begins.
2. How long should we sleep for? How long is too long and how short is too short?

#### Solution

The solution is instead to "park" the thread when it is currently paused, meaning it is no longer active and is waiting
to be "unparked" by another thread, consuming no CPU cycles.

```java
// runs on buzzer-audio thread
private void play() {
    line.start();

    byte[] buffer = new byte[512];
    while (running) {
        while (!playing && running) {
            line.flush();
            LockSupport.park();
        }

        for (int i = 0; i < buffer.length; i++) {
            buffer[i] = (byte) ((i % 100 < 50) ? 100 : -100);
        }

        line.write(buffer, 0, buffer.length);
    }

    line.stop();
    line.close();
}

public void start() {
    playing = true;
    LockSupport.unpark(audioThread);
}

public void stop() {
    // thread will park itself when ready
    playing = false;
}
```

Now when no audio is being played, the thread is parked and woken up again when we call `Buzzer::start`. This reduced
CPU usage from an average of ~13% to ~0.5%. This is a significant 26x reduction in resource usage!

Note also how I avoid flushing every loop in the second version, I only flush when the thread is being parked. This also
improves performance slightly.

## License

This project is licensed under the GNU Affero General Public License v3.0 or
later (AGPL-3.0-or-later). See the [LICENSE](LICENSE) file for the full
license text.

[1]: https://sw.kovidgoyal.net/kitty/keyboard-protocol/
[2]: https://github.com/kripod/chip8-roms/
[3]: https://github.com/Timendus/chip8-test-suite
[4]: https://github.com/Timendus/chip8-test-suite#the-test
[5]: https://github.com/antoniskalou/chip8j/releases/latest
