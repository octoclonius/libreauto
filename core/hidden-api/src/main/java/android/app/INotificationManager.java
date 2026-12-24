package android.app;

import android.content.ComponentName;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.RemoteException;
import java.util.List;

public interface INotificationManager extends IInterface {
    List<ComponentName> getEnabledNotificationListeners(int userId) throws RemoteException;

    abstract class Stub extends Binder implements INotificationManager {
        public static INotificationManager asInterface(IBinder obj) {
            throw new RuntimeException("Stub!");
        }
    }
}
