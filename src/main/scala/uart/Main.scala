package uart

import chisel3._

object Main extends App {
  emitVerilog(new UartTop(clockHz = 100000000), Array("--target-dir", "generated"))
}