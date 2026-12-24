package android.app;

import android.os.Bundle;
import android.os.IInterface;
import android.os.RemoteException;
import java.util.List;

public interface IActivityTaskManager extends IInterface {
    int startActivityFromRecents(int taskId, Bundle options) throws RemoteException;

    void moveRootTaskToDisplayOnTopOrBottom(int taskId, int displayId, boolean onTop)
            throws RemoteException;

    List<ActivityTaskManager.RootTaskInfo> getAllRootTaskInfos() throws RemoteException;

    void focusTopTask(int displayId) throws RemoteException;
}
