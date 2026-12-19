package uart

import chisel3._
import chisel3.util._

class UartTop(clockHz: Int, baud: Int = 115200) extends Module {
  val io = IO(new Bundle {

    // inputs
    val rx = Input(Bool())

    // outputs
    val tx = Output(Bool())

  })

  val transmitter = Module(new UartTx(clockHz, baud))
  val receiver    = Module(new UartRx(clockHz, baud))

  receiver.io.rx       := io.rx
  transmitter.io.bits  := receiver.io.bits
  transmitter.io.valid := receiver.io.valid
  io.tx                := transmitter.io.tx

}
