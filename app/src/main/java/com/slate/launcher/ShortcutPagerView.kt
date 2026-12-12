package com.slate.launcher

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class ShortcutPage {
    HOME, LIBRARY;

    fun destination(direction: Direction): ShortcutPage? = when {
        this == HOME && direction == Direction.LEFT -> LIBRARY
        this == LIBRARY && direction == Direction.RIGHT -> HOME
        else -> null
    }
}

internal fun horizontalPageDirection(dx: Float, dy: Float, threshold: Int): Direction? =
    when {
        abs(dx) < threshold || abs(dy) > abs(dx) * 0.65f -> null
        dx < 0 -> Direction.LEFT
        else -> Direction.RIGHT
    }

/** Positive progress and velocity point from the active page toward its neighbor. */
internal fun shouldAdvancePage(
    progress: Float,
    velocity: Float,
    distanceThreshold: Float,
    flingThreshold: Float
): Boolean = progress > 0f &&
    (velocity >= flingThreshold || progress >= distanceThreshold && velocity > -flingThreshold)

/** Owns horizontal swipes once they pass touch slop, sending CANCEL to the prior child. */
internal class ShortcutPagerView(
    context: Context,
    private val home: View,
    private val library: View
) : FrameLayout(context) {
    var pagingEnabled: () -> Boolean = { false }
    var preparePage: (ShortcutPage) -> Unit = {}
    var onPageChanged: (ShortcutPage) -> Unit = {}

    private val config = ViewConfiguration.get(context)
    private val density = resources.displayMetrics.density
    private val flingThreshold = maxOf(config.scaledMinimumFlingVelocity.toFloat(), 350f * density)
    private var page = ShortcutPage.LIBRARY
    private var startX = 0f
    private var startY = 0f
    private var pagingAllowed = false
    private var dragging = false
    private var displacement = 0f
    private var tracker: VelocityTracker? = null
    private var settleAnimator: ValueAnimator? = null

    init {
        clipChildren = true
        addView(library, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(home, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        updatePages()
    }

    /** Programmatic navigation, including Android Home, overrides any unfinished gesture. */
    fun setPage(next: ShortcutPage) {
        val running = settleAnimator
        settleAnimator = null
        running?.cancel()
        resetTouch()
        page = next
        displacement = 0f
        updatePages()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w != oldw) setPage(page)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (settleAnimator != null) return true
                resetTouch()
                startX = event.x
                startY = event.y
                pagingAllowed = pagingEnabled() && width > 0
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> resetTouch()
            MotionEvent.ACTION_MOVE -> if (pagingAllowed) {
                val dx = event.x - startX
                val dy = event.y - startY
                val direction = horizontalPageDirection(dx, dy, config.scaledTouchSlop)
                if (direction != null) {
                    beginDrag(event)
                    return true
                }
                // Vertical scrolling keeps the child in control for the rest of this touch.
                if (abs(dy) > config.scaledTouchSlop) pagingAllowed = false
            }
        }
        return super.onInterceptTouchEvent(event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (settleAnimator != null) return true
        if (!pagingAllowed && !dragging) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (dragging) {
                    tracker?.addMovement(event)
                    movePages(event.x)
                } else if (horizontalPageDirection(
                        event.x - startX, event.y - startY, config.scaledTouchSlop
                    ) != null
                ) {
                    beginDrag(event)
                } else if (abs(event.y - startY) > config.scaledTouchSlop) {
                    pagingAllowed = false
                }
            }
            MotionEvent.ACTION_UP -> {
                if (dragging) {
                    tracker?.addMovement(event)
                    tracker?.computeCurrentVelocity(1000, config.scaledMaximumFlingVelocity.toFloat())
                    movePages(event.x)
                    val progress = displacement * directionSign
                    val velocity = (tracker?.xVelocity ?: 0f) * directionSign
                    val threshold = (width * 0.25f).coerceIn(48f * density, 120f * density)
                    settle(shouldAdvancePage(progress, velocity, threshold, flingThreshold))
                } else resetTouch()
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                if (dragging) settle(advance = false) else resetTouch()
            }
        }
        return true
    }

    private val directionSign: Int get() = if (page == ShortcutPage.HOME) -1 else 1
    private val neighbor: ShortcutPage get() =
        if (page == ShortcutPage.HOME) ShortcutPage.LIBRARY else ShortcutPage.HOME

    private fun beginDrag(event: MotionEvent) {
        dragging = true
        tracker = VelocityTracker.obtain().also { it.addMovement(event) }
        preparePage(neighbor)
        movePages(event.x)
    }

    private fun movePages(x: Float) {
        displacement = (x - startX).let {
            if (page == ShortcutPage.HOME) it.coerceIn(-width.toFloat(), 0f)
            else it.coerceIn(0f, width.toFloat())
        }
        updatePages()
    }

    private fun settle(advance: Boolean) {
        val next = if (advance) neighbor else page
        val target = if (advance) width.toFloat() * directionSign else 0f
        resetTouch()
        if (!ValueAnimator.areAnimatorsEnabled() || abs(target - displacement) < 1f) {
            finishSettling(next)
            return
        }
        val animation = ValueAnimator.ofFloat(displacement, target).apply {
            duration = (120 + 100 * abs(target - displacement) / width).roundToInt().toLong()
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                displacement = it.animatedValue as Float
                updatePages()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (settleAnimator === animation) finishSettling(next)
                }
            })
        }
        settleAnimator = animation
        animation.start()
    }

    private fun finishSettling(next: ShortcutPage) {
        settleAnimator = null
        val changed = next != page
        setPage(next)
        if (changed) onPageChanged(next)
    }

    private fun resetTouch() {
        tracker?.recycle()
        tracker = null
        pagingAllowed = false
        dragging = false
    }

    private fun updatePages() {
        val homeActive = page == ShortcutPage.HOME
        val bothVisible = dragging || settleAnimator != null
        home.translationX = displacement - if (homeActive) 0f else width.toFloat()
        library.translationX = displacement + if (homeActive) width.toFloat() else 0f
        setPageVisibility(home, homeActive, bothVisible)
        setPageVisibility(library, !homeActive, bothVisible)
    }

    private fun setPageVisibility(view: View, active: Boolean, bothVisible: Boolean) {
        view.visibility = if (active || bothVisible) View.VISIBLE else View.INVISIBLE
        view.importantForAccessibility = if (active) View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            else View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    override fun onDetachedFromWindow() {
        setPage(page)
        super.onDetachedFromWindow()
    }
}
