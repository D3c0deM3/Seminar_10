package uz.ttpu.framephases

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * One demo at a time, as the seminar asks. To switch demos, change [CURRENT_DEMO]
 * and re-run the app, then filter Logcat by the tag shown next to each entry.
 * (A switcher UI is deliberately left out: it would add its own composition,
 * layout and draw work to the logs.)
 */
private val CURRENT_DEMO = Demo.LectureTree

enum class Demo(val tag: String) {
    LectureTree("Phases"),            // Q4
    Padding("Phases"),                // Q5
    Offset("Phases"),                 // Q6
    OffsetExperiment("Phases"),       // Q6 experiment
    Color("Phases"),                  // Q7 (Canvas)
    ColorBackground("Phases"),        // Q7 (background(color))
    ParallaxSlow("Parallax"),         // Q9
    ParallaxFast("Parallax"),         // Q9
    ScrollToTopNaive("Derived"),      // Q10
    ScrollToTopDerived("Derived"),    // Q10
    Parent("Skip"),                   // Q11 step 1
    ParentLambda("Skip"),             // Q11 step 2
    Cyclic("Cycle"),                  // Q13
    CyclicFixed("Cycle"),             // Q13
    StackBelow("StackBelow"),         // Q14
    StackBelowThree("StackBelow"),    // Q14, third child
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                ShowDemo(CURRENT_DEMO)
            }
        }
    }
}

@Composable
fun ShowDemo(demo: Demo) {
    when (demo) {
        Demo.LectureTree -> LectureTree()
        Demo.Padding -> PaddingDemo()
        Demo.Offset -> OffsetDemo()
        Demo.OffsetExperiment -> OffsetDemoExperiment()
        Demo.Color -> ColorDemo()
        Demo.ColorBackground -> ColorDemoBackground()
        Demo.ParallaxSlow -> ParallaxSlow()
        Demo.ParallaxFast -> ParallaxFast()
        Demo.ScrollToTopNaive -> ScrollToTopNaive()
        Demo.ScrollToTopDerived -> ScrollToTopDerived()
        Demo.Parent -> Parent()
        Demo.ParentLambda -> ParentLambda()
        Demo.Cyclic -> CyclicDemo()
        Demo.CyclicFixed -> CyclicFixed()
        Demo.StackBelow -> StackBelowDemo()
        Demo.StackBelowThree -> StackBelowThreeDemo()
    }
}
