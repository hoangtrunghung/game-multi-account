package javax.microedition.lcdui;

public interface GraphicsConstants {
    int TOP = 0;
    int LEFT = 0;
    int HCENTER = 1;
    int VCENTER = 2;
    int BOTTOM = 32; // thực tế MIDP dùng bit: TOP=0, BOTTOM=32, VCENTER=64, LEFT=0, RIGHT=32, HCENTER=64
    int RIGHT = 32;
    int BASELINE = 64;

    int TRANS_NONE = 0;
    int TRANS_MIRROR_ROT180 = 1;
    int TRANS_MIRROR = 2;
    int TRANS_ROT180 = 3;
    int TRANS_MIRROR_ROT270 = 4;
    int TRANS_ROT90 = 5;
    int TRANS_ROT270 = 6;
    int TRANS_MIRROR_ROT90 = 7;
}