package brainfsck.test

import chisel3._
import chisel3.util._
import chisel3.simulator.scalatest.ChiselSim
import org.scalatest.flatspec.AnyFlatSpec
import brainfsck._
import scala.util.Random
import scala.collection.mutable.ArrayBuffer

class PassthroughBufferTest extends Module {
    val io = IO(new Bundle {
        val writePort = Flipped(Decoupled(UInt(16.W)))
        val readPort  = Decoupled(UInt(16.W))
    })

    val inputDelay  = Module(new RandomDelay(16, true, true))
    val buffer      = Module(new PassthroughBuffer(16))
    val outputDelay = Module(new RandomDelay(16, true, true))

    inputDelay.io.writePort  <> io.writePort
    inputDelay.io.readPort   <> buffer.io.writePort
    outputDelay.io.writePort <> buffer.io.readPort
    outputDelay.io.readPort  <> io.readPort
}

class PassthroughBufferSpec extends AnyFlatSpec with ChiselSim {
    private val N_ITERATIONS = 65536

    "PassthroughBuffer" should "have the same input and output sequence even with random delay" in {
        simulate (new PassthroughBufferTest) { dut =>
            val rng = new Random
            val writeSeq = ArrayBuffer.empty[Int]
            val readSeq  = ArrayBuffer.empty[Int]
            var writeValue = rng.nextInt(65536)
            var inputValid = false
            for (i <- 1 to N_ITERATIONS) {
                val outputReady = rng.nextBoolean
                dut.io.readPort.ready.poke(outputReady.B)
                val outputValid = dut.io.readPort.valid.peekBoolean
                val outputData  = dut.io.readPort.bits.peek.litValue.toInt
                dut.clock.step()
                // attempt to read
                val inputReady = dut.io.writePort.ready.peekBoolean
                if (outputValid && outputReady) {
                    readSeq.append(outputData)
                }
                // attempt to write
                dut.io.writePort.bits.poke(writeValue.U)
                dut.io.writePort.valid.poke(inputValid.B)
                if (inputValid && inputReady) {
                    writeSeq.append(writeValue)
                }
                // prepare for the next cycle
                if (!inputValid || inputReady) {
                    writeValue = rng.nextInt(65536)
                }
                if (inputValid && inputReady) {
                    inputValid = rng.nextBoolean
                } else {
                    inputValid = inputValid || rng.nextBoolean
                }
            }
            // number of data not read <= number of modules
            assert(writeSeq.length-readSeq.length <= 3)
            assert(writeSeq.slice(0, readSeq.length) == readSeq)
        }
    }
}
