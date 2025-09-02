package brainfsck.test

import chisel3._
import chisel3.simulator.scalatest.ChiselSim
import org.scalatest.flatspec.AnyFlatSpec
import brainfsck._
import scala.util.Random
import scala.collection.mutable.ArrayBuffer

class DataMemSpec extends AnyFlatSpec with ChiselSim {
    private val CAPACITY     = 1024
    private val N_ITERATIONS = 8 * CAPACITY

    private val MEM_WRITE   = 0
    private val SHIFT_LEFT  = 1
    private val SHIFT_RIGHT = 2

    private val rng = new Random

    def randomData = rng.nextInt(256)

    def randomOperation = {
        val n = rng.nextInt(4)
        if (n == 0) {
            MEM_WRITE
        } else if (n == 1) {
            SHIFT_LEFT
        } else {
            SHIFT_RIGHT
        }
    }

    "DataMem" should "behave the same as the simulated one" in {
        simulate (new DataMem(CAPACITY)) { dut =>
            // create a shadow memory that should have the same content with the DUT
            val shadowBuffer = ArrayBuffer.fill[Int](CAPACITY)(0)
            var shadowPtr = 0
            for (i <- 1 to N_ITERATIONS) {
                val operation = randomOperation
                val writeValue = randomData
                dut.io.writeValue.poke(writeValue)
                if (operation == SHIFT_LEFT) {
                    shadowPtr = (shadowPtr + CAPACITY - 1) % CAPACITY
                    dut.io.shiftLeft.poke(true.B)
                    dut.io.shiftRight.poke(false.B)
                    dut.io.writeEnable.poke(false.B)
                } else if (operation == SHIFT_RIGHT) {
                    shadowPtr = (shadowPtr + CAPACITY + 1) % CAPACITY
                    dut.io.shiftLeft.poke(false.B)
                    dut.io.shiftRight.poke(true.B)
                    dut.io.writeEnable.poke(false.B)
                } else if (operation == MEM_WRITE) {
                    shadowBuffer(shadowPtr) = writeValue
                    dut.io.shiftLeft.poke(false.B)
                    dut.io.shiftRight.poke(false.B)
                    dut.io.writeEnable.poke(true.B)
                }
                dut.clock.step(1)
                dut.io.readValue.expect(
                    shadowBuffer(shadowPtr),
                    s"Test failed on step ${i}: lastOperation=${operation}, ptr=${shadowPtr}."
                )
            }
        }
    }
}
