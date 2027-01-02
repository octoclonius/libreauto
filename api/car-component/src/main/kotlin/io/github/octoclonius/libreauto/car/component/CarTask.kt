package io.github.octoclonius.libreauto.car.component

import android.os.UserHandle
import java.util.Objects

/** Information about a task on one of the displays of a car. */
public class CarTask(
    /** The id of the task. */
    public val taskId: Int,
    /** The package name of the app that the task belongs to. */
    public val packageName: String,
    /** The user profile that the app is running in. */
    public val user: UserHandle,
    /** Whether the task is on the cluster display instead of the main display. */
    public val isOnCluster: Boolean,
    /** Whether the task is in the foreground of the main display. */
    public val isInFront: Boolean,
) {
    override fun equals(other: Any?): Boolean =
        other is CarTask &&
            taskId == other.taskId &&
            packageName == other.packageName &&
            user == other.user &&
            isOnCluster == other.isOnCluster &&
            isInFront == other.isInFront

    override fun hashCode(): Int = Objects.hash(taskId, packageName, user, isOnCluster, isInFront)

    override fun toString(): String =
        "CarTask(taskId=$taskId, packageName=$packageName, user=$user, isOnCluster=$isOnCluster, " +
            "isInFront=$isInFront)"
}
