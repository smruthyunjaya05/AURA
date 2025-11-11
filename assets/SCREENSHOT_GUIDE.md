# 📸 AURA Screenshot & Assets Guide

This guide explains how to capture and organize screenshots for the AURA AI Assistant project.

## 📁 Assets Folder Structure

```
assets/
├── screenshots/                 # App screenshots for README
│   ├── aura_logo.png           # AURA logo/icon (200x200px)
│   ├── home_screen.png         # Home screen with greeting
│   ├── chat_interface.png      # Chat conversation interface
│   ├── voice_interface.png     # Voice recognition screen
│   ├── model_management.png    # Model download/selection
│   └── voice_visualization.png # Voice orb animation
├── docs/                       # Additional documentation
│   ├── FEATURES.md            # Detailed features list
│   ├── API_REFERENCE.md       # SDK integration guide
│   └── TROUBLESHOOTING.md     # Common issues and solutions
└── branding/                   # Brand assets
    ├── logo_variants/         # Different logo versions
    ├── color_palette.png      # AURA color scheme
    └── typography_guide.png   # Font usage examples
```

## 📱 Required Screenshots

### 1. **Home Screen** (`home_screen.png`)

**Capture Requirements:**

- Golden gradient background visible
- Personalized greeting "Hello [Name]" prominently displayed
- Model status card (either "AURA is ready!" or model selection)
- Professional golden theme throughout
- Clean, uncluttered interface

**Capture Instructions:**

1. Open AURA app to home screen
2. Ensure a model is loaded (shows "AURA is ready!" card)
3. Make sure golden gradient is fully visible
4. Capture in portrait orientation
5. Crop to remove status bar if needed

### 2. **Chat Interface** (`chat_interface.png`)

**Capture Requirements:**

- Active conversation with multiple messages
- User messages (black bubbles) on the right
- AI responses (dark bubbles) on the left
- Golden chat input field at bottom
- "MIC" button visible
- No greeting text (should be hidden during chat)

**Capture Instructions:**

1. Start a conversation with AURA
2. Exchange 3-4 messages to show conversation flow
3. Ensure last message is from AURA (AI response)
4. Capture while chat input is visible but empty
5. Include both user and AI message bubbles

### 3. **Voice Interface** (`voice_interface.png`)

**Capture Requirements:**

- Full-screen voice interface
- Large golden orb in center
- "AURA is listening" status text
- Dynamic wave animations (if possible to capture)
- Dark radial gradient background
- Clean three-button layout at bottom

**Capture Instructions:**

1. Tap "MIC" button from chat interface
2. Grant microphone permission if prompted
3. Tap the golden orb to start listening
4. Capture while orb is animated (waves visible)
5. Ensure "AURA is listening" text is shown

### 4. **Model Management** (`model_management.png`)

**Capture Requirements:**

- List of available AI models
- Download progress or "Download" buttons visible
- "Load Model" buttons for downloaded models
- "Active" status indicator for current model
- Golden accents throughout the interface

**Capture Instructions:**

1. Open app when no model is loaded
2. Show model list with some models downloadable
3. If possible, show one model downloading (progress bar)
4. Capture the model selection interface
5. Ensure golden theme is prominent

### 5. **Voice Visualization** (`voice_visualization.png`)

**Capture Requirements:**

- Close-up of the dynamic orb
- Visible wave patterns inside the orb
- Multiple expanding circles (5 layers)
- Mathematical sine wave patterns
- Voice amplitude response (larger waves)

**Capture Instructions:**

1. Open voice interface
2. Start speaking to activate voice detection
3. Speak loudly to show maximum wave expansion
4. Capture during peak animation
5. Focus on the orb and wave details

### 6. **AURA Logo** (`aura_logo.png`)

**Requirements:**

- Clean app icon or logo design
- 200x200 pixels minimum
- Transparent background preferred
- Golden color scheme
- Professional appearance

## 📐 Screenshot Specifications

### Technical Requirements

- **Resolution**: 1080x1920 (or device native resolution)
- **Format**: PNG (for transparency support)
- **Orientation**: Portrait for mobile screenshots
- **Quality**: High quality, no compression artifacts
- **File Size**: Under 2MB per image

### Styling Guidelines

- **Consistent Lighting**: Use the same device brightness
- **Clean Backgrounds**: Remove distractions from device
- **Golden Theme**: Ensure AURA's golden theme is prominent
- **Professional Look**: No personal information visible
- **Clear Text**: All text should be legible

## 🎨 Branding Assets

### Logo Variants Needed

1. **Primary Logo** - Full AURA wordmark with icon
2. **Icon Only** - Just the AURA symbol/icon
3. **Horizontal Layout** - For wide spaces
4. **Monochrome** - Single color versions
5. **Dark/Light** - Versions for different backgrounds

### Color Palette Documentation

Create a visual guide showing:

- Primary Golden (`#FFD86B`)
- Deep Golden (`#D4AF37`)
- Burnished Golden (`#B8860B`)
- Jet Black (`#070707`)
- Charcoal (`#0F0F0F`)
- Off White (`#FAFAFA`)

### Typography Guide

Show examples of:

- Large greeting text (36sp, monospace)
- Body text (14sp, system default)
- Button text (12sp, medium weight)
- Status text (11sp, regular weight)

## 📝 Screenshot Checklist

Before capturing screenshots, ensure:

- [ ] AURA app is properly built and installed
- [ ] AI model is downloaded and loaded
- [ ] Microphone permission is granted
- [ ] Device has clean, professional background
- [ ] Screen brightness is set consistently
- [ ] No personal information is visible
- [ ] Golden theme is prominent throughout
- [ ] All text is clear and readable
- [ ] Screenshots represent current app version

## 🔧 Post-Processing

### Image Editing Guidelines

1. **Crop appropriately** - Remove unnecessary status bars
2. **Maintain aspect ratio** - Don't distort the interface
3. **Consistent sizing** - All screenshots should be similar dimensions
4. **Color correction** - Ensure golden theme is vibrant
5. **No filters** - Keep screenshots authentic to the app

### Optimization

- Optimize file sizes for web use
- Maintain image quality for README display
- Consider creating thumbnail versions
- Test images in markdown preview

## 📤 Usage in README

The screenshots will be used in the README.md file with specific dimensions:

```markdown
<!-- Home screen - large feature image -->
<img src="assets/screenshots/home_screen.png" alt="Home Screen" width="60%"/>

<!-- Feature grid - smaller images -->
<img src="assets/screenshots/chat_interface.png" alt="Chat Interface" width="95%"/>
```

Ensure all images look good at these sizes and maintain clarity when scaled.

## 🚀 Final Tips

- **Capture multiple options** - Take several shots of each screen
- **Test in README** - Preview how images look in markdown
- **Update regularly** - Refresh screenshots when UI changes
- **Backup originals** - Keep full-resolution versions
- **Document changes** - Note any UI updates that affect screenshots

---