package brainfsck

import chisel3._
import chisel3.util._

class UartTx extends Module {
    val io = IO(new Bundle {
        val dataPort = Flipped(Decoupled(UInt(8.W)))
        val tx = UInt(1.W)
    })

    private val shiftReg = RegInit(1.U(1.W) ## 0xff.U(8.W) ## 1.U(1.W))
    private val countReg = RegInit(1.U(1.W) ## 0xff.U(8.W) ## 1.U(1.W))

    private val ready = countReg(0)
    private val valid = io.dataPort.valid

    shiftReg := Mux(ready&&valid, 1.U(1.W)##io.dataPort.bits##0.U(1.W), 1.U(1.W)##shiftReg(9, 1))
    countReg := Mux(ready&&valid, 1.U(1.W)##0.U(9.W),                   1.U(1.W)##countReg(9, 1))

    io.dataPort.ready := ready
    io.tx := shiftReg(0)
}
