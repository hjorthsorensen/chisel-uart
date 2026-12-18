package uart

import chisel3._
import chisel3.util._

object UartTx {
  object State extends ChiselEnum {
    val Idle, Start, Data, Stop = Value
  }
}

class UartTx(clockHz: Int, baud: Int = 115200) extends Module {
  import UartTx.State._
  val io = IO(new Bundle {

    // inputs
    val valid = Input(Bool())
    val bits  = Input(UInt(8.W))
    // outputs
    val ready = Output(Bool())
    val tx    = Output(Bool())

  })

  val txNext = WireDefault(true.B)
  val txReg  = RegNext(txNext, true.B)
  // default values for output
  io.ready := false.B
  io.tx    := txReg

  // baudgen module //
  val baudGen = Module(new BaudGenerator(clockHz, baud, oversamplingFactor = 1))
  baudGen.io.clear := false.B

  val shiftReg = RegInit(0.U(8.W))

  val bitCounter = RegInit(0.U(3.W))

  val state = RegInit(Idle)

  switch(state) {
    is(Idle) {
      io.ready := true.B
      when(io.valid) {
        shiftReg   := io.bits
        bitCounter := 0.U
        baudGen.io.clear := true.B
        state := Start

      }
    }
    is(Start) {
      io.ready := false.B
      txNext   := false.B
      when(baudGen.io.tick) {
        state := Data
      }
    }
    is(Data) {
      txNext := shiftReg(0)
      when(baudGen.io.tick) {
        when(bitCounter === 7.U) {
          state := Stop
        }.otherwise {
          shiftReg   := shiftReg >> 1
          bitCounter := bitCounter + 1.U
        }
      }
    }
    is(Stop) {
      when(baudGen.io.tick) {
        state := Idle
      }
    }
  }

}
