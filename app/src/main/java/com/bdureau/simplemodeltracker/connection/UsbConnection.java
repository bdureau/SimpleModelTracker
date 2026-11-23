package com.bdureau.simplemodeltracker.connection;
/**
 *
 *   @description: This is the USB connection class. Not that the input strean has been overwritten
 *   from the USB library to fix a bug
 *
 *   @author: boris.dureau@neuf.fr
 *
 **/
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import android.util.Log;


import com.felhr.usbserial.UsbSerialDevice;
import com.felhr.usbserial.UsbSerialInterface;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;

import java.util.concurrent.ArrayBlockingQueue;


public class UsbConnection {

    UsbSerialDevice serialPort;
    UsbDeviceConnection connection;
    SerialInputStream usbInputStream;
    private boolean isUSBConnected = false;

    public boolean connect( UsbManager usbManager,UsbDevice device, int baudRate) {
        boolean connected = false;
        connection = usbManager.openDevice(device);
        if (connection == null) {
            Log.d("SERIAL", "CANNOT OPEN DEVICE");
            setUSBConnected(false);
            return false;
        }
        serialPort = UsbSerialDevice.createUsbSerialDevice(device, connection);
        if (serialPort != null) {
            if (serialPort.open()) { //Set Serial Connection Parameters.

                serialPort.setBaudRate(baudRate);
                /*serialPort.setDataBits(UsbSerialInterface.DATA_BITS_8);
                serialPort.setStopBits(UsbSerialInterface.STOP_BITS_1);
                serialPort.setParity(UsbSerialInterface.PARITY_NONE);
                serialPort.setFlowControl(UsbSerialInterface.FLOW_CONTROL_OFF);*///ok

                usbInputStream = new SerialInputStream(serialPort);

                connected = true;
            } else {
                Log.d("SERIAL", "PORT NOT OPEN");
            }
        } else {
            Log.d("SERIAL", "PORT IS NULL");
        }
        if (!connected)
            closeAll();
        setUSBConnected(connected);
        return connected;

    }

    // Closes the input stream first (it unblocks a reader), then the port and the device
    private void closeAll() {
        if (usbInputStream != null) {
            usbInputStream.close();
            usbInputStream = null;
        }
        if (serialPort != null) {
            try {
                serialPort.close();
            } catch (RuntimeException e) {
                Log.d("SERIAL", "error closing the port", e);
            }
            serialPort = null;
        }
        if (connection != null) {
            connection.close();
            connection = null;
        }
    }

    public void Disconnect() {
        closeAll();
        setUSBConnected(false);
    }

    public void write (String data) {
        if (serialPort != null)
            serialPort.write(data.getBytes());
    }

    public void flush () {
     //not implemented
    }

    public void clearInput() {
        if (usbInputStream == null)
            return;
        try {
            usbInputStream.skip(usbInputStream.available());
        } catch (IOException e) {
        }
    }

    public InputStream getInputStream () {
        return usbInputStream;
    }
    public void setUSBConnected(boolean UsbConnected) {
        isUSBConnected = UsbConnected;
    }

    public boolean getUSBConnected() {
        return isUSBConnected;
    }
    /**
     * Created by BDUREAU on 29/07/2017.
     * Do not use the class from USB serial because the available method always return 0
     */
   public class SerialInputStream extends InputStream implements UsbSerialInterface.UsbReadCallback
    {
        protected final UsbSerialInterface device;
        // 4 KB: several seconds of NMEA at 9600 baud
        protected final ArrayBlockingQueue<Integer> data = new ArrayBlockingQueue<>(4096);

        protected volatile boolean is_open;

        public SerialInputStream(UsbSerialInterface mydevice)
        {
            this.device = mydevice;
            is_open = true;
            device.read(this);
        }

        @Override
        public int available() throws IOException {

            return data.size();
        }

        @Override
        public int read()
        {
            while (is_open)
            {
                try
                {
                    return data.take();
                } catch (InterruptedException e)
                {
                    // ignore, will be retried by while loop
                }
            }
            return -1;
        }

        @Override
        public void close()
        {
            is_open = false;
            // never blocks: room is made for the end of stream marker
            data.clear();
            data.offer(-1);
        }

        public void onReceivedData(byte[] new_data)
        {
            if (!is_open)
                return;
            for (byte b : new_data)
            {
                // offer does not block the USB thread: if the buffer is full the oldest
                // byte is dropped (the sentence will fail its checksum and be ignored)
                if (!data.offer(((int) b) & 0xff)) {
                    data.poll();
                    data.offer(((int) b) & 0xff);
                }
            }
        }
    }

}
