# FiChat UI/UX Implementation Plan

Implement the new minimalist modern UI for the FiChat Bluetooth Mesh messaging app based on 10 mockup pages.

## User Review Required

> [!IMPORTANT]
> The implementation involves a significant UI overhaul. While the underlying Bluetooth Mesh service and data layers remain intact, the visual design and navigation flow will be completely replaced to match the requested mIRC-inspired minimalist look.

## Proposed Changes

### Design System & Theme

#### [MODIFY] [Color.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/theme/Color.kt)
- Update colors to match the palette: Navy Gelap (#081326), Slate Gray (#68768D), Abu-abu sangat muda (#F6F8FB), etc.

#### [MODIFY] [Type.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/theme/Type.kt)
- Update typography to use modern sans-serif fonts with the requested hierarchy.

#### [MODIFY] [Theme.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/theme/Theme.kt)
- Enforce the new design system and set rounded corners to 16–24 dp.

---

### Reusable Components

#### [NEW] [FiChatComponents.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/components/FiChatComponents.kt)
- Implement minimalist reusable components: `FiChatTopBar`, `LetterAvatar`, `MeshMessageRow`, `CommandChip`, `PrimaryButton`, `FiChatBottomNavigation`, etc.

---

### Screens & Navigation

#### [MODIFY] [ChatModels.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/data/model/ChatModels.kt)
- Update `FiChatTab` to match the 4 main bottom nav tabs and sub-screens.

#### [NEW] [OnboardingScreen.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/screens/OnboardingScreen.kt)
- Implement "Mulai tanpa akun" screen with identity generation.

#### [NEW] [MeshChatScreen.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/screens/MeshChatScreen.kt)
- Implement the mIRC-style public chat screen.

#### [NEW] [NearbyUsersScreen.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/screens/NearbyUsersScreen.kt)
- Radar-view and list of nearby mesh devices.

#### [NEW] [PrivateChatScreen.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/screens/PrivateChatScreen.kt)
- E2EE private chat implementation.

#### [NEW] [CommunityScreens.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/screens/CommunityScreens.kt)
- Community list and Community Room screens.

#### [NEW] [TransferScreen.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/screens/TransferScreen.kt)
- Local file transfer status and history.

#### [NEW] [NetworkStatusScreen.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/screens/NetworkStatusScreen.kt)
- Mesh topology and network metrics.

#### [NEW] [SOSScreen.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/screens/SOSScreen.kt)
- Security SOS feature with long-press activation.

#### [NEW] [ProfileScreen.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/screens/ProfileScreen.kt)
- User profile and settings grouping.

---

### Main Activity Integration

#### [MODIFY] [MainActivity.kt](file:///C:/Users/Restu/AndroidStudioProjects/Vicinify/app/src/main/java/com/visentastudio/fichat/ui/activities/MainActivity.kt)
- Wire up the new screens with the `ChatState` and `MeshService`.
- Replace the main `FiChatApp` composable with the new navigation logic.

## Verification Plan

### Automated Tests
- Run Gradle build to ensure no compilation errors.
- (Optional) Implement unit tests for identity generation logic.

### Manual Verification
- Deploy to device/emulator.
- Verify navigation between all 10 pages.
- Check that the UI matches the mockup descriptions (mIRC style, colors, rounded corners).
- Ensure SOS long-press works.
- Verify that keyboard handling doesn't obscure chat inputs.
- Test both portrait orientations and different screen sizes.
