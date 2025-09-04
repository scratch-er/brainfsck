package brainfsck

import chisel3._
import circt.stage.ChiselStage

class FpgaTop extends Module {
    val io = IO(new Bundle {
        val tx = Output(UInt(1.W))
        val romPort = Flipped(new RomPort(8))
    })

    private val outputBuffer = Module(new PassthroughBuffer(8))
    private val mem = Module(new DataMem(8))
    private val core = Module(new Brainfsck(8))
    private val uartTx = Module(new UartTx)

    core.io.memPort <> mem.io
    core.io.romPort <> io.romPort
    core.io.outputPort <> outputBuffer.io.writePort
    core.io.inputPort.valid := false.B
    core.io.inputPort.bits := 0.U(8.W)
    outputBuffer.io.readPort <> uartTx.io.dataPort
    io.tx := uartTx.io.tx
}

object FpgaTop extends App {
    private val chiselStageArgs = Array(
        "Elaborate",
        "--target-dir", "target/src/main/sv",
    )

    // additional firrtl options
    // see https://github.com/OSCPU/chisel-playground
    // and https://github.com/chipsalliance/chisel/blob/main/src/test/scala-2/circtTests/stage/ChiselStageSpec.scala
    private val firtoolOptions = Array(
            "--lowering-options=" + List(
            // make yosys happy
            // see https://github.com/llvm/circt/blob/main/docs/VerilogGeneration.md
            "disallowLocalVariables",
            "disallowPackedArrays",
            "locationInfoStyle=wrapInAtSquareBracket"
        ).reduce(_ + "," + _)
    )

    ChiselStage.emitSystemVerilogFile(new FpgaTop, chiselStageArgs, firtoolOptions)
    MiFile.emitMiFile(SimulatedRom.fileToInstrSeq("src/main/bf/hello.bf"), "target/src/main/mi/hello.mi")
}
