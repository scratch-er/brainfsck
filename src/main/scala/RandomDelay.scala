package brainfsck

import chisel3._
import chisel3.util._

class LsfrRng(initState: UInt, mask: UInt) extends Module {
    require(initState.getWidth==mask.getWidth, "The state and mask must have the same width.")
    val randomNumber = IO(Output(UInt()))

    private val state = RegInit(initState)
    state := (state & mask).xorR ## state(state.getWidth-1, 1)
    randomNumber := state
}

class RandomDelay(xlen: Int, readDealy: Boolean, writeDelay: Boolean) extends Module {
    val writePort = IO(Flipped(Decoupled(UInt(xlen.W))))
    val readPort  = IO(Decoupled(UInt(xlen.W)))

    private val buffer = Reg(UInt(xlen.W))
    private val bufferValid = RegInit(false.B)
    readPort.bits := buffer

    private val writeHappens = writePort.ready && writePort.valid
    private val readHappens  = readPort.ready && readPort.valid

    buffer := Mux(writeHappens, writePort.bits, buffer)
    bufferValid := MuxCase(bufferValid, Seq(
        writeHappens -> true.B,
        readHappens  -> false.B,
    ))

    private val rng = Module(new LsfrRng(0x5eed.U(16.W), 0xb400.U(16.W)))

    // This assumes that ready can be deasserted.
    writePort.ready := !bufferValid && (!writeDelay.B || rng.randomNumber(15))
    // This ensures that valid cannot be deasserted.
    private val readValidHold = RegInit(false.B)
    readValidHold := Mux(writeHappens, rng.randomNumber(0), readValidHold||rng.randomNumber(0))
    readPort.valid := bufferValid && (!readDealy.B || readValidHold)
}
