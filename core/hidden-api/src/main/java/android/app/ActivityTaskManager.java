package android.app;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.List;

public class ActivityTaskManager {
    ActivityTaskManager() {
        throw new RuntimeException("Stub!");
    }

    public static ActivityTaskManager getInstance() {
        throw new RuntimeException("Stub!");
    }

    public static IActivityTaskManager getService() {
        throw new RuntimeException("Stub!");
    }

    public List<ActivityManager.RunningTaskInfo> getTasks(int maxNum,
            boolean filterOnlyVisibleRecents, boolean keepIntentExtra, int displayId) {
        throw new RuntimeException("Stub!");
    }

    public void registerTaskStackListener(TaskStackListener listener) {
        throw new RuntimeException("Stub!");
    }

    public void unregisterTaskStackListener(TaskStackListener listener) {
        throw new RuntimeException("Stub!");
    }

    public boolean removeTask(int taskId) {
        throw new RuntimeException("Stub!");
    }

    public static class RootTaskInfo extends TaskInfo implements Parcelable {
        public static final Parcelable.Creator<RootTaskInfo> CREATOR = null;

        public RootTaskInfo() {
            throw new RuntimeException("Stub!");
        }

        @Override
        public int describeContents() {
            throw new RuntimeException("Stub!");
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            throw new RuntimeException("Stub!");
        }
    }
}
