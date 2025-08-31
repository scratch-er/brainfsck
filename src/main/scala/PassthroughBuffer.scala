package brainfsck

import chisel3._
import chisel3.util._

class PassthroughBuffer(xlen: Int) extends Module {
    val writePort = IO(Flipped(Decoupled(UInt(xlen.W))))
    val readPort  = IO(Decoupled(UInt(xlen.W)))

    val buffer = Reg(UInt(xlen.W))
    val bufferValid = RegInit(false.B)

    buffer := Mux(
        bufferValid,
        Mux(writePort.valid &&  readPort.ready, writePort.bits, buffer),
        Mux(writePort.valid && !readPort.ready, writePort.bits, buffer)
    )
    bufferValid := Mux(
        bufferValid,
        writePort.valid || !readPort.ready,
        writePort.valid && !readPort.ready
    )

    writePort.ready := !bufferValid || readPort.ready
    readPort.valid  := bufferValid || writePort.valid
    readPort.bits   := Mux(bufferValid, buffer, writePort.bits)
}
