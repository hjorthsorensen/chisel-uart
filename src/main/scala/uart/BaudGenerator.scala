package uart

import chisel3._
import chisel3.util._

/** Baud rate generator.
  *
  * Divides the system clock down to a one-cycle `tick` pulse that occurs
  * `baud * oversamplingFactor` times per second. The tick is meant to be used as an
  * enable signal, not as a clock, so the whole UART runs in a single clock domain.
  *
  * The clock divisor is rounded to the nearest integer. Elaboration fails if the
  * divisor is below 2, or if the resulting baud rate is off by more than 2 %.
  * 
  * Asserting clear restarts the count, so the next tick comes a full period later.
  *
  * @param clockHz            system clock frequency in Hz
  * @param baud               target baud rate in bits per second, e.g. 115200 (standard rate)
  * @param oversamplingFactor ticks per bit: 1 for the transmitter, 16 for the receiver
  */
class BaudGenerator(clockHz: Int, baud: Int = 115200, oversamplingFactor: Int = 1) extends Module {
  val io = IO(new Bundle {

    // inputs
    val clear = Input(Bool())

    // outputs
    val tick = Output(Bool())
  })
  // requirements
  require(baud > 0, "baud must be positive")
  require(clockHz > 0, "clockHz must be positive")
  require(oversamplingFactor >= 1, "oversamplingFactor must be at least 1")

  val exactDivisor = clockHz / (baud.toDouble * oversamplingFactor)
  val clockDivisor = math.round(exactDivisor).toInt

  require(clockDivisor >= 2, s"clock divisor too small ($clockDivisor), clock too slow for this baud rate")

  val actualBaud   = clockHz.toDouble / (clockDivisor * oversamplingFactor)
  val errorPercent = math.abs(actualBaud - baud) / baud * 100
  require(errorPercent < 2.0, f"baud error too large: $errorPercent%.2f%%")

  val counter  = RegInit(0.U(log2Ceil(clockDivisor).W))
  val maxCount = clockDivisor - 1
  val atMax    = counter === maxCount.U

  when(io.clear || atMax) {
    counter := 0.U
  }.otherwise {
    counter := counter + 1.U
  }

  io.tick := atMax
}
