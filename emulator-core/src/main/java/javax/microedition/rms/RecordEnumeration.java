// RecordEnumeration.java
package javax.microedition.rms;

public interface RecordEnumeration {
    int numRecords();
    byte[] nextRecord() throws InvalidRecordIDException, RecordStoreNotOpenException, RecordStoreException;
    int nextRecordId() throws InvalidRecordIDException;
    byte[] previousRecord() throws InvalidRecordIDException, RecordStoreNotOpenException, RecordStoreException;
    int previousRecordId() throws InvalidRecordIDException;
    void reset();
    boolean hasNextElement();
    boolean hasPreviousElement();
    void destroy();
    void keepUpdated(boolean keepUpdated);
    boolean isKeptUpdated();
    void rebuild();
}