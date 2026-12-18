package uart

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class BaudGeneratorSpec extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "BaudGenerator"

  def checkTicks(dut: BaudGenerator, divisor: Int, times: Int = 50): Unit = {
    for (i <- 0 until times) {
      val shouldTick = i % divisor == divisor - 1
      dut.io.tick.expect(shouldTick.B)
      dut.clock.step()
    }
  }

  def expectRejected(clockHz: Int, baud: Int, oversamplingFactor: Int = 1): Unit = {
    assertThrows[IllegalArgumentException] {
      test(new BaudGenerator(clockHz = clockHz, baud = baud, oversamplingFactor = oversamplingFactor)) { _ => }
    }
  }

  it should "tick for the first time after divisor cycles" in test(new BaudGenerator(clockHz = 1000, baud = 100)) { dut =>
    val divisor = 10
    for (i <- 0 until divisor - 1) {
      dut.io.tick.expect(false.B)
      dut.clock.step()
    }
    dut.io.tick.expect(true.B)
  }

  it should "restart the count when clear is asserted" in test(new BaudGenerator(clockHz = 1000, baud = 100)) { dut =>
    val divisor = 10

    dut.io.clear.poke(false.B)
    dut.clock.step(5)

    dut.io.clear.poke(true.B)
    dut.clock.step()
    dut.io.clear.poke(false.B)

    // now it should take the same as the first test, that means that our clear worked
    for (i <- 0 until divisor - 1) {
      dut.io.tick.expect(false.B)
      dut.clock.step()
    }
    dut.io.tick.expect(true.B)
  }

  it should "tick every divisor cycles" in test(new BaudGenerator(clockHz = 1000, baud = 100)) { dut =>
    checkTicks(dut, 10)
  }

  it should "tick with 16x oversampling" in test(new BaudGenerator(clockHz = 16000, baud = 100, oversamplingFactor = 16)) { dut =>
    checkTicks(dut, 10)
  }

  it should "reject baud = 0" in {
    expectRejected(clockHz = 1000, baud = 0)
  }

  it should "reject clockHz = 0" in {
    expectRejected(clockHz = 0, baud = 100)
  }

  it should "reject oversamplingFactor = 0" in {
    expectRejected(clockHz = 1000, baud = 100, oversamplingFactor = 0)
  }

  it should "reject a clock that is too slow (divisor < 2)" in {
    // 100 / 100 = 1
    expectRejected(clockHz = 100, baud = 100)
  }

  it should "reject a baud error above 2%" in {
    // 1050 / 100 = 10.5, rounds to 11, actual baud ≈ 95.5, error ≈ 4.5%
    expectRejected(clockHz = 1050, baud = 100)
  }
}
