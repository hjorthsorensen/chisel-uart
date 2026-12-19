package uart

import chisel3._
import chisel3.util._

object UartRx {
  object State extends ChiselEnum {
    val Idle, Start, Data, Stop = Value
  }
}

/** UART receiver, 8N1 format (8 data bits, no parity, 1 stop bit).
  *
  * Receives bytes from the asynchronous `rx` line. The input first passes through a
  * two-flip-flop synchronizer to avoid metastability. An internal [[BaudGenerator]]
  * with 16x oversampling is restarted on the falling edge of the start bit, so the
  * receiver can sample the middle of each bit:
  *
  *  - Start bit: checked after 8 ticks (half a bit). If the line is high again, it was
  *    a glitch and the receiver returns to idle.
  *  - Data bits: sampled every 16 ticks, LSB first, and shifted into a register.
  *  - Stop bit: checked after 16 more ticks. If it is not high (framing error), the
  *    byte is dropped.
  *
  * When a valid byte has been received, `valid` is high for exactly one clock cycle,
  * and `bits` holds the byte in that cycle. The receiver has no backpressure: the
  * byte must be taken in that cycle. `bits` changes while the next byte is being
  * received, so it is only meaningful when `valid` is high.
  *
  * @param clockHz system clock frequency in Hz
  * @param baud    baud rate in bits per second, e.g. 115200
  */
class UartRx(clockHz: Int, baud: Int = 115200) extends Module {
  import UartRx.State._
  val io = IO(new Bundle {

    // inputs
    val rx = Input(Bool())

    // outputs
    val bits  = Output(UInt(8.W))
    val valid = Output(Bool())

  })

  io.valid := false.B

  val rxSync1 = RegNext(io.rx, true.B)
  val rxSync  = RegNext(rxSync1, true.B)

  // baudgen module //
  val baudGen = Module(new BaudGenerator(clockHz, baud, oversamplingFactor = 16))
  baudGen.io.clear := false.B

  val tickCounter = RegInit(0.U(4.W))
  val shiftReg    = RegInit(0.U(8.W))
  val bitCounter  = RegInit(0.U(3.W))

  val state = RegInit(Idle)

  switch(state) {
    is(Idle) {
      when(!rxSync) {
        baudGen.io.clear := true.B
        tickCounter      := 0.U
        state            := Start
      }
    }
    is(Start) {
      when(baudGen.io.tick) {
        when(tickCounter === 7.U) {
          when(!rxSync) {
            tickCounter := 0.U
            bitCounter  := 0.U
            state       := Data
          }.otherwise {
            state := Idle
          }
        }.otherwise {
          tickCounter := tickCounter + 1.U
        }
      }
    }
    is(Data) {
      when(baudGen.io.tick) {
        when(tickCounter === 15.U) {
          shiftReg    := Cat(rxSync, shiftReg(7, 1))
          tickCounter := 0.U
          when(bitCounter === 7.U) {
            state := Stop
          }.otherwise {
            bitCounter := bitCounter + 1.U
          }
        }.otherwise {
          tickCounter := tickCounter + 1.U
        }
      }
    }
    is(Stop) {
      when(baudGen.io.tick) {
        when(tickCounter === 15.U) {
          when(rxSync) {
            io.valid := true.B
            state    := Idle
          }.otherwise {
            io.valid := false.B
            state    := Idle
          }

        }.otherwise {
          tickCounter := tickCounter + 1.U
        }
      }
    }
  }

  io.bits := shiftReg
}
