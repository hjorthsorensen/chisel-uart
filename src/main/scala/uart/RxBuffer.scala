package uart

import chisel3._
import chisel3.util._

object RxBuffer {
  object State extends ChiselEnum {
    val Empty, Full = Value
  }
}

/** Single-byte buffer for the UART receiver.
  *
  * Turns the receiver's one-cycle `valid` pulse into a byte that waits until it is
  * taken. When `inValid` is high and the buffer is empty, `inBits` is stored and
  * `outValid` goes high. The byte stays available on `outBits` until the consumer
  * sets `outReady` high, which empties the buffer.
  *
  * A byte that arrives while the buffer is full is dropped.
  */
class RxBuffer extends Module {
  import RxBuffer.State._

  val io = IO(new Bundle {
    // from the receiver
    val inValid = Input(Bool())
    val inBits  = Input(UInt(8.W))

    // to the consumer
    val outValid = Output(Bool())
    val outBits  = Output(UInt(8.W))
    val outReady = Input(Bool())
  })

  val state   = RegInit(Empty)
  val dataReg = RegInit(0.U(8.W))

  // default values for outputs
  io.outValid := false.B
  io.outBits  := dataReg

  switch(state) {
    is(Empty) {
      when(io.inValid) {
        dataReg := io.inBits
        state   := Full
      }
    }
    is(Full) {
      io.outValid := true.B
      when(io.outReady) {
        state := Empty
      }
    }
  }
}