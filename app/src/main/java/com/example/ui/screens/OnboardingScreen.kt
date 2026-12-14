package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.theme.AnimalDarkFg
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.FoodDarkFg
import com.example.ui.theme.LandmarkDarkFg
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme
import com.example.ui.theme.PlantDarkFg
import com.example.ui.theme.ProductDarkFg
import com.example.ui.theme.ShowcaseDarkFrame
import com.example.ui.theme.ShowcaseDarkInnerCard
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val title: String,
    val description: String,
    val buttonLabel: String
)

private val onboardingPages = listOf(
    OnboardingPageData(
        title = "Scan Anything",
        description = "Point your camera at plants, landmarks, products, pets, or food to identify everything in one shot.",
        buttonLabel = "Next"
    ),
    OnboardingPageData(
        title = "Discover More",
        description = "Get rich details across five everyday categories — from care tips to nutrition and product specs.",
        buttonLabel = "Next"
    ),
    OnboardingPageData(
        title = "Understand Instantly",
        description = "Every object is recognized with confidence scores and organized automatically in your scan history.",
        buttonLabel = "Get Started"
    )
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .testTag("onboarding_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Skip bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onFinished)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("onboarding_skip_button")
            ) {
                Text(
                    text = "Skip",
                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 520.dp)
        ) { pageIndex ->
            val page = onboardingPages[pageIndex]
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Dark showcase visual frame preserved across both Light and Dark themes per Figma
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(ShowcaseDarkFrame)
                        .border(1.dp, Color(0xFF26334D), RoundedCornerShape(24.dp))
                ) {
                    when (pageIndex) {
                        0 -> OnboardingShowcaseSlide1()
                        1 -> OnboardingShowcaseSlide2()
                        else -> OnboardingShowcaseSlide3()
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = page.title,
                    style = MultiScanTextStyles.DisplayTitle,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = page.description,
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        // Indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(onboardingPages.size) { index ->
                val active = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(if (active) 24.dp else 7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) colors.primary else colors.border)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        val currentPage = pagerState.currentPage
        GradientPrimaryButton(
            text = onboardingPages[currentPage].buttonLabel,
            trailingIcon = Icons.AutoMirrored.Outlined.ArrowForward,
            onClick = {
                if (currentPage < onboardingPages.lastIndex) {
                    scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                } else {
                    onFinished()
                }
            },
            testTag = "onboarding_primary_button",
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "${currentPage + 1} of ${onboardingPages.size}",
            style = MultiScanTextStyles.Caption,
            color = colors.textTertiary,
            modifier = Modifier.padding(bottom = 18.dp)
        )
    }
}

@Composable
private fun OnboardingShowcaseSlide1() {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_living_room),
            contentDescription = "Living room sample",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x550B1120))
        )

        // Corner reticle frame
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
        ) {
            val len = 28.dp.toPx()
            val sw = 3.dp.toPx()
            val c = Color.White.copy(alpha = 0.88f)
            // TL
            drawLine(c, Offset(0f, 0f), Offset(len, 0f), sw, StrokeCap.Round)
            drawLine(c, Offset(0f, 0f), Offset(0f, len), sw, StrokeCap.Round)
            // TR
            drawLine(c, Offset(size.width - len, 0f), Offset(size.width, 0f), sw, StrokeCap.Round)
            drawLine(c, Offset(size.width, 0f), Offset(size.width, len), sw, StrokeCap.Round)
            // BL
            drawLine(c, Offset(0f, size.height), Offset(len, size.height), sw, StrokeCap.Round)
            drawLine(c, Offset(0f, size.height - len), Offset(0f, size.height), sw, StrokeCap.Round)
            // BR
            drawLine(c, Offset(size.width - len, size.height), Offset(size.width, size.height), sw, StrokeCap.Round)
            drawLine(c, Offset(size.width, size.height - len), Offset(size.width, size.height), sw, StrokeCap.Round)
        }

        // Floating detection tags
        FloatingDetectionTag(
            label = "Aloe Vera",
            dotColor = PlantDarkFg,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 54.dp)
        )
        FloatingDetectionTag(
            label = "Smartphone",
            dotColor = ProductDarkFg,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 34.dp, bottom = 52.dp)
        )
        FloatingDetectionTag(
            label = "Golden Retriever",
            dotColor = AnimalDarkFg,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp, top = 28.dp)
        )
    }
}

@Composable
private fun FloatingDetectionTag(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = Color(0xDD0F172A),
        border = BorderStroke(1.dp, Color(0xFF334155))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFFF8FAFC)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingShowcaseSlide2() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(22.dp)
    ) {
        FlowRow(
            modifier = Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShowcaseCategoryPill("Plants", PlantDarkFg, Icons.Outlined.Eco)
            ShowcaseCategoryPill("Landmarks", LandmarkDarkFg, Icons.Outlined.LocationCity)
            ShowcaseCategoryPill("Products", ProductDarkFg, Icons.Outlined.Inventory2)
            ShowcaseCategoryPill("Animals", AnimalDarkFg, Icons.Outlined.Pets)
            ShowcaseCategoryPill("Food", FoodDarkFg, Icons.Outlined.Restaurant)
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(54.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(BrandBlue, BrandViolet))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.CameraAlt,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun ShowcaseCategoryPill(
    label: String,
    accent: Color,
    icon: ImageVector
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ShowcaseDarkInnerCard,
        border = BorderStroke(1.dp, Color(0xFF28354E))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFF8FAFC)
            )
        }
    }
}

@Composable
private fun OnboardingShowcaseSlide3() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ShowcaseDarkInnerCard,
            border = BorderStroke(1.dp, Color(0xFF28354E))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Scan Results",
                            style = MultiScanTextStyles.CardTitle,
                            color = Color(0xFFF8FAFC)
                        )
                        Text(
                            text = "4 objects · Living room",
                            style = MultiScanTextStyles.Caption,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF132E28)
                    ) {
                        Text(
                            text = "Done",
                            style = MultiScanTextStyles.Micro.copy(fontWeight = FontWeight.SemiBold),
                            color = PlantDarkFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                MiniResultRow("Aloe Vera", PlantDarkFg, "98%")
                Spacer(modifier = Modifier.height(8.dp))
                MiniResultRow("Golden Retriever", AnimalDarkFg, "96%")
                Spacer(modifier = Modifier.height(8.dp))
                MiniResultRow("Smartphone", ProductDarkFg, "94%")
                Spacer(modifier = Modifier.height(8.dp))
                MiniResultRow("Fruit Bowl", FoodDarkFg, "92%")
            }
        }
    }
}

@Composable
private fun MiniResultRow(
    name: String,
    dotColor: Color,
    percent: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF16213B))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = name,
            style = MultiScanTextStyles.BodyMedium.copy(fontWeight = FontWeight.Medium),
            color = Color(0xFFF8FAFC),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = percent,
            style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
            color = Color(0xFF94A3B8)
        )
    }
}
