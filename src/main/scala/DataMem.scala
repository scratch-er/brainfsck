package brainfsck

import chisel3._
import chisel3.util._

class DataMem(capacity: Int) extends Module {
    val readValue      = IO(Output(UInt(8.W)))
    val writeEnable    = IO(Input(Bool()))
    val shiftLeft      = IO(Input(Bool()))
    val shiftRight     = IO(Input(Bool()))
    val writeValue     = IO(Input(UInt(8.W)))

    private val regs = Vector.fill(capacity)(RegInit(0.U(8.W)))

    private val regsShiftLeft  = regs.slice(1, capacity) ++ Vector(regs(0))
    private val regsShiftRight = Vector(regs.last) ++ regs.slice(0, capacity-1)

    regs(0) := Mux1H(Seq(
        writeEnable -> writeValue,
        shiftLeft   -> regs(1),
        shiftRight  -> regs(capacity-1),
        (!writeEnable && !shiftLeft && !shiftRight) -> regs(0),
    ))

    for (i <- 1 until capacity) {
        regs(i) := Mux1H(Seq(
            shiftLeft  -> regsShiftLeft(i),
            shiftRight -> regsShiftRight(i),
            (!shiftLeft && !shiftRight) -> regs(i),
        ))
    }

    readValue := regs(0)
}
