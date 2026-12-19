package uart

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class UartTxSpec extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "UartTx"

  def sendByte(dut: UartTx, value: Int): Unit = {
    dut.io.bits.poke(value.U)
    dut.io.valid.poke(true.B)
    dut.clock.step()
    dut.io.valid.poke(false.B)
  }

  def checkFrame(dut: UartTx, value: Int, divisor: Int = 10): Unit = {
    // middle of start bit
    dut.clock.step(divisor / 2)
    dut.io.tx.expect(false.B)

    // middle of each data bit, LSB first
    for (i <- 0 until 8) {
      val expectedBit = ((value >> i) & 1) == 1
      dut.clock.step(divisor)
      dut.io.tx.expect(expectedBit.B)
    }

    // middle of stop bit
    dut.clock.step(divisor)
    dut.io.tx.expect(true.B)
  }

  it should "be idle after reset" in test(new UartTx(clockHz = 1000, baud = 100)) { dut =>
    dut.io.valid.poke(false.B)
    dut.io.tx.expect(true.B)
    dut.io.ready.expect(true.B)
  }

  it should "stay idle when nothing is sent" in test(new UartTx(clockHz = 1000, baud = 100)) { dut =>
    dut.io.valid.poke(false.B)
    for (i <- 0 until 50) {
      dut.io.tx.expect(true.B)
      dut.io.ready.expect(true.B)
      dut.clock.step()
    }
  }

  it should "go busy after accepting a byte" in test(new UartTx(clockHz = 1000, baud = 100)) { dut =>
    dut.io.ready.expect(true.B)
    dut.io.bits.poke(5.U)
    dut.io.valid.poke(true.B)
    dut.clock.step()
    dut.io.valid.poke(false.B)
    dut.io.ready.expect(false.B)
  }

  it should "become ready again after the frame" in test(new UartTx(clockHz = 1000, baud = 100)) { dut =>
    val divisor   = 10
    val framebits = 10

    sendByte(dut, 5)
    for (i <- 0 until divisor * framebits) {
      dut.io.ready.expect(false.B)
      dut.clock.step()
    }
    dut.io.ready.expect(true.B)
  }

  it should "ignore valid high if tx is busy" in test(new UartTx(clockHz = 1000, baud = 100)) { dut =>
    // first byte is accepted, tx is now busy (cycle 1)
    sendByte(dut, 3)

    // step into the middle of the frame (cycle 21)
    dut.clock.step(20)

    // try to send a second byte while busy (cycle 22 after this)
    sendByte(dut, 5)

    // rest of the first frame: ready stays low (cycles 22–100)
    for (i <- 0 until 79) {
      dut.io.ready.expect(false.B)
      dut.clock.step()
    }

    // frame is done, and no second frame starts: ready stays high
    for (i <- 0 until 50) {
      dut.io.ready.expect(true.B)
      dut.clock.step()
    }
  }

  it should "send the correct frame" in test(new UartTx(clockHz = 1000, baud = 100)) { dut =>
    val value = 3
    sendByte(dut, value)
    dut.clock.step(5)
    dut.io.tx.expect(false.B)
    for (i <- 0 until 8) {
      val expectedBit = ((value >> i) & 1) == 1
      dut.clock.step(10)
      dut.io.tx.expect(expectedBit.B)
    }
    dut.clock.step(10)
    dut.io.tx.expect(true.B)
  }

  it should "send two bytes back-to-back correctly" in test(new UartTx(clockHz = 1000, baud = 100)) { dut =>
    dut.io.valid.poke(false.B)

    // first byte
    sendByte(dut, 0x5a)
    checkFrame(dut, 0x5a)

    // from the middle of the stop bit (cycle 96) to the end of the frame (cycle 101)
    dut.clock.step(5)
    dut.io.ready.expect(true.B)

    // second byte, sent as soon as the tx is ready
    sendByte(dut, 0xa5)
    checkFrame(dut, 0xa5)
  }
}
