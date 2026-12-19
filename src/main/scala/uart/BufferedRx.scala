package uart

import chisel3._

/** UART receiver with a single-byte output buffer.
  *
  * Combines [[UartRx]] and [[RxBuffer]]. A received byte stays on `bits` with `valid`
  * high until the consumer sets `ready` high, in the same ready/valid style as
  * [[UartTx]].
  *
  * @param clockHz system clock frequency in Hz
  * @param baud    baud rate in bits per second, e.g. 115200
  */
class BufferedRx(clockHz: Int, baud: Int = 115200) extends Module {
  val io = IO(new Bundle {
    // inputs
    val rx    = Input(Bool())
    val ready = Input(Bool())

    // outputs
    val valid = Output(Bool())
    val bits  = Output(UInt(8.W))
  })

  val receiver = Module(new UartRx(clockHz, baud))
  val buffer   = Module(new RxBuffer)

  receiver.io.rx      := io.rx
  buffer.io.inValid   := receiver.io.valid
  buffer.io.inBits    := receiver.io.bits
  buffer.io.outReady  := io.ready

  io.valid := buffer.io.outValid
  io.bits  := buffer.io.outBits
}