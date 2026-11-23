package com.bdureau.simplemodeltracker;
/**
 * @description: This class instanciate pretty much everything including the connection
 * @author: boris.dureau@neuf.fr
 **/

import android.Manifest;
import android.app.Application;

import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.os.Build;
import android.os.Handler;
import android.util.Log;

import androidx.core.content.ContextCompat;
import com.bdureau.simplemodeltracker.config.GlobalConfig;
import com.bdureau.simplemodeltracker.connection.BluetoothConnection;
import com.bdureau.simplemodeltracker.connection.UsbConnection;
import com.bdureau.simplemodeltracker.nmea.Parser;

import java.io.IOException;
import java.io.InputStream;

import java.util.Locale;

/**
 * @description: This is quite a major class used everywhere because it can point to your connection,
 * appconfig
 * @author: boris.dureau@neuf.fr
 **/
public class ConsoleApplication extends Application {
    private static boolean DataReady = false;
    public long lastReceived = 0;
    public String commandRet = "";

    private volatile boolean exit = false;
    private GlobalConfig AppConf = null;
    private String address, moduleName;
    private String myTypeOfConnection = "bluetooth";

    private BluetoothConnection BTCon = null;
    private UsbConnection UsbCon = null;

    private Handler mHandler;

    public void setHandler(Handler mHandler) {
        this.mHandler = mHandler;
    }

    //public String lastReadResult;
    public String lastData;

    @Override
    public void onCreate() {

        super.onCreate();
        AppConf = new GlobalConfig(this);
        AppConf.ReadConfig();
        BTCon = new BluetoothConnection();
        UsbCon = new UsbConnection();

        myTypeOfConnection = AppConf.getConnectionTypeValue();
    }

    public void setConnectionType(String TypeOfConnection) {
        myTypeOfConnection = TypeOfConnection;
    }

    public String getConnectionType() {
        return myTypeOfConnection;
    }

    public void setAddress(String bTAddress) {
        address = bTAddress;
    }

    public String getAddress() {
        return address;
    }

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String bTmoduleName) {
        moduleName = bTmoduleName;
    }

    public InputStream getInputStream() {
        InputStream tmpIn = null;
        if (myTypeOfConnection.equals("bluetooth")) {
            tmpIn = BTCon.getInputStream();
        } else {
            tmpIn = UsbCon.getInputStream();
        }
        return tmpIn;
    }

    public void setConnected(boolean Connected) {
        if (myTypeOfConnection.equals("bluetooth")) {
            BTCon.setBTConnected(Connected);
        } else {
            UsbCon.setUSBConnected(Connected);
        }
    }

    public UsbConnection getUsbCon() {
        return UsbCon;
    }

    public boolean getConnected() {
        boolean ret = false;
        if (myTypeOfConnection.equals("bluetooth")) {
            ret = BTCon.getBTConnected();
        } else {
            ret = UsbCon.getUSBConnected();
        }
        return ret;
    }

    // connect to the bluetooth adapter
    public boolean connect() {
        boolean state = false;
        //appendLog("connect:");
        Log.d("TAG", "connecting BT ...");
        if (myTypeOfConnection.equals("bluetooth")) {
            Log.d("TAG", "connecting BT 2...");
            if (ContextCompat.checkSelfPermission(ConsoleApplication.this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_DENIED) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    //getApplicationContext()
                    Log.d("TAG", "connecting BT 3...");
                    //ActivityCompat.requestPermissions(this.getApplicationContext(), new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 2);
                    return false;
                }
            }
            state = BTCon.connect(address, getApplicationContext());
            setConnectionType("bluetooth");
            if (!state) {
                Log.d("TAG", "Disconnected");
                Disconnect();
                BTCon.setBTConnected(false);
                return false;
            }
            // wait (3 s max) for the socket to be really connected
            long timer2 = System.currentTimeMillis();
            while ((System.currentTimeMillis() - timer2) < 3000) {
                state = BTCon.getBtSocket() != null && BTCon.getBtSocket().isConnected();
                if (state)
                    break;
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            if (!state) {
                Log.d("TAG", "Disconnected");
                Disconnect();
                BTCon.setBTConnected(false);
            }
        }
        return state;
    }

    // connect to the USB
    public boolean connect(UsbManager usbManager, UsbDevice device, int baudRate) {
        boolean state = false;
        if (myTypeOfConnection.equals("usb")) {
            state = UsbCon.connect(usbManager, device, baudRate);
            setConnectionType("usb");

            if (!state)
                Disconnect();
        }
        return state;
    }

    public void Disconnect() {
        if (myTypeOfConnection.equals("bluetooth")) {
            BTCon.Disconnect();
        } else {
            UsbCon.Disconnect();
        }
    }

    public void flush() {
        if (myTypeOfConnection.equals("bluetooth")) {
            BTCon.flush();
        }
    }

    public void write(String data) {
        if (myTypeOfConnection.equals("bluetooth")) {
            BTCon.write(data);
        } else {
            UsbCon.write(data);
        }
    }

    public void clearInput() {
        if (myTypeOfConnection.equals("bluetooth")) {
            BTCon.clearInput();
        } else {
            UsbCon.clearInput();
        }
    }

    public void setExit(boolean b) {
        this.exit = b;
    }

    // longest valid NMEA sentence is 82 characters: anything longer is garbage
    private static final int MAX_SENTENCE_LENGTH = 120;
    // sentence being received; kept between two calls of ReadResult so that nothing is lost
    private StringBuilder pendingSentence = null;
    // prefix of the value returned by ReadResult when the connection is lost
    public static final String READ_ERROR = "error:";

    /**
     * Reads the data received during "timeout" ms and sends every GGA, RMC and VTG sentence
     * (any talker: $GP, $GN, $GL ...) to the handler.
     * Never blocks: the stream is only read when data is available, and the method returns
     * when the stream is closed (disconnection).
     *
     * @return "" or, if the connection is lost, a message starting with READ_ERROR
     */
    public String ReadResult(long timeout) {
        this.exit = false;
        lastData = "";
        long start = System.currentTimeMillis();
        try {
            while (!this.exit) {
                if ((System.currentTimeMillis() - start) > timeout)
                    break;
                InputStream in = getInputStream();
                if (in == null || in.available() <= 0) {
                    // nothing to read: wait a little instead of looping at full speed
                    try {
                        Thread.sleep(10);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    continue;
                }
                int b = in.read();
                if (b < 0) {
                    // end of stream: the connection has been closed
                    pendingSentence = null;
                    return READ_ERROR + "end of stream";
                }
                char ch = (char) b;
                if (ch == '$') {
                    pendingSentence = new StringBuilder("$");
                } else if (pendingSentence != null) {
                    if (ch == '\n' || ch == '\r') {
                        String sentence = pendingSentence.toString();
                        pendingSentence = null;
                        handleSentence(sentence);
                    } else {
                        pendingSentence.append(ch);
                        if (pendingSentence.length() > MAX_SENTENCE_LENGTH)
                            pendingSentence = null;
                    }
                }
            }
        } catch (IOException e) {
            pendingSentence = null;
            return READ_ERROR + e.getMessage();
        }
        return "";
    }

    private void handleSentence(String sentence) {
        if (sentence.length() < 2)
            return;
        lastData = sentence;
        String type = Parser.sentenceType(sentence);
        if (Parser.TYPE_GGA.equals(type) || Parser.TYPE_RMC.equals(type) || Parser.TYPE_VTG.equals(type)) {
            if (mHandler != null)
                mHandler.obtainMessage(1, sentence).sendToTarget();
        } else if (sentence.startsWith("$UNKNOWN")) {
            setDataReady(true);
            commandRet = "UNKNOWN";
        }
    }

    public void setDataReady(boolean value) {
        DataReady = value;
    }

    public boolean getDataReady() {
        return DataReady;
    }


    public Configuration getAppLocal() {

        Locale locale = null;
        if (AppConf.getApplicationLanguage() == 1) {
            locale = Locale.FRENCH;//new Locale("fr_FR");
        } else if (AppConf.getApplicationLanguage() == 2) {
            locale = Locale.ENGLISH;//new Locale("en_US");
        } else {
            locale = Locale.getDefault();
        }


        Configuration config = new Configuration();
        config.locale = locale;
        return config;

    }


    public GlobalConfig getAppConf() {
        return AppConf;
    }

    public void setAppConf(GlobalConfig value) {
        AppConf = value;
    }
}

