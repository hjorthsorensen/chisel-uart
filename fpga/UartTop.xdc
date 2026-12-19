## Basys 3 constraints for UartTop (UART echo)
## Port names match the generated Verilog: clock, reset, io_rx, io_tx

set_property IOSTANDARD LVCMOS33 [get_ports *]

## Clock signal (100 MHz)
set_property PACKAGE_PIN W5 [get_ports clock]
create_clock -add -name sys_clk_pin -period 10.00 -waveform {0 5} [get_ports clock]

## Buttons
# btnC as reset (active high: pressed = reset)
set_property PACKAGE_PIN U18 [get_ports reset]

## UART (USB-UART bridge)
# TX = FPGA -> PC, RX = PC -> FPGA
set_property PACKAGE_PIN A18 [get_ports io_tx]
set_property PACKAGE_PIN B18 [get_ports io_rx]

## Board configuration
set_property CFGBVS VCCO [current_design]
set_property CONFIG_VOLTAGE 3.3 [current_design]
