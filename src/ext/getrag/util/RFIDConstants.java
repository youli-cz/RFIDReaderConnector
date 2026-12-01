package ext.getrag.util;

public class RFIDConstants {
	
	public static String IP = "10.230.155.50;10.230.155.1";
    public static short[] AntennaIDs = {1, 2, 3, 4};
    public static String COM = "COM3";
    public static String ThingworxURL = "ws://10.230.130.157:8080/Thingworx/WS";
    public static String AppKey = "762a7529-16da-4b31-90fe-545ac56ef45e";
    public static int ScanRate = 1000;
    // A tag may trigger again after it has not been read for this interval.
    public static long TagAbsenceMillis = 3000;

}
