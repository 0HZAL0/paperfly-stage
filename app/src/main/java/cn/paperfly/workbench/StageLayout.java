package cn.paperfly.workbench;

import cn.paperfly.workbench.model.WorkspaceStyle;

/** Pure placement policy shared by previews, gestures and fullscreen canvas sizing. All outputs are physical pixels. */
final class StageLayout {
    static final float SIDE_YAW = 28f;
    static final float DOCK_INSET_DP = 62;
    static final float PRIMARY_HORIZONTAL_MARGIN_DP = 8;
    static final float PHONE_TOP_RAIL_MAX_WIDTH_DP = 600f;
    static final float TOP_RAIL_HANDLE_GAP_DP = 10f;
    static final float TOP_RAIL_DOCK_GAP_DP = 8f;
    // iQOO reference: far/near vertical edges ≈ 0.917, with a shared vertical vanishing point.
    static final float SIDE_EDGE_RATIO = 11f / 12f;

    /** Reused per View. All camera geometry is in scene pixels, independent of Android density. */
    static final class CardPose {
        float pivotX, pivotY, translationX, translationY, scale, scaleY, yaw, cameraDistance;
        void set(float x, float y, float scale, int canvasWidth, float yaw, float horizon) {
            set(x,y,scale,scale,canvasWidth,yaw,horizon);
        }
        void set(float x,float y,float scale,float scaleY,int canvasWidth,float yaw,float horizon){
            float width=canvasWidth*scale;
            setShared(x,y,scale,scaleY,canvasWidth,yaw,horizon,width,yaw<0?x+width:x);
        }
        void setShared(float x,float y,float scale,float scaleY,int canvasWidth,float yaw,float horizon,float groupWidth,float groupPivotX){
            this.scale = scale;
            this.scaleY = scaleY;
            this.yaw = Math.max(-SIDE_YAW, Math.min(SIDE_YAW, yaw));
            float progress = Math.abs(this.yaw) / SIDE_YAW;
            float ratio = 1 - (1 - SIDE_EDGE_RATIO) * progress;
            double angle = Math.toRadians(Math.abs(this.yaw));
            float projectedWidth = groupWidth * (float)Math.cos(angle) * ratio;
            float inset = (groupWidth - projectedWidth) / 2;
            pivotX = (groupPivotX-x)/scale;
            // Every card rotates around the same scene horizon, not its own centre.
            pivotY = (horizon - y) / scaleY;
            translationX = x - pivotX * (1 - scale) + (this.yaw < 0 ? -inset : inset);
            translationY = y - pivotY * (1 - scaleY);
            cameraDistance = progress > .0001f
                    ? groupWidth * (float)Math.sin(angle) * ratio / (1 - ratio)
                    : groupWidth * 6;
        }
    }
    static final class Bounds {
        final float left, top, right, bottom;
        Bounds(float left, float top, float right, float bottom) {
            this.left = left; this.top = top; this.right = right; this.bottom = bottom;
        }
        float width() { return right - left; }
        float height() { return bottom - top; }
    }

    private final int width, height, windowCount;
    private final float density;
    private final boolean fullscreen;
    private final WorkspaceStyle style;
    float dockInset;

    StageLayout(int width, int height, float density, boolean fullscreen, int windowCount, WorkspaceStyle style) {
        if (width < 0 || height < 0 || density <= 0 || !Float.isFinite(density)
                || windowCount < 0)
            throw new IllegalArgumentException("Invalid scene dimensions");
        this.width = width; this.height = height; this.density = density; this.fullscreen = fullscreen;
        this.windowCount = windowCount; this.style = style;
    }

    boolean matches(int width, int height, float density, boolean fullscreen, int windowCount, WorkspaceStyle style) {
        return this.width == width && this.height == height && this.density == density && this.fullscreen == fullscreen
                && this.windowCount == windowCount && this.style == style;
    }

    private static float baseRailWidthFor(int width,int height,float density,WorkspaceStyle style){
        return Math.min(Math.round((height > width ? style.portraitRailDp : style.landscapeRailDp) * density),
                width * style.maxRailFraction);
    }
    static float railWidthFor(int width, int height, float density, WorkspaceStyle style) {
        float base=baseRailWidthFor(width,height,density,style);
        if(style.cardMode==WorkspaceStyle.CARDS_ICONS)return Math.min(base,(56+(height>width?8:12))*density);
        return style.cardMode==WorkspaceStyle.CARDS_COMPACT?base*.82f:base;
    }

    static boolean usesTopRail(int width, int height, float density, WorkspaceStyle style) {
        return style.topRailInPhonePortrait && height > width && width / density < PHONE_TOP_RAIL_MAX_WIDTH_DP;
    }

    static int fullPrimaryLeft(int width, int height, float density, WorkspaceStyle style) {
        return usesTopRail(width, height, density, style) ? 0
                : Math.round(railWidthFor(width, height, density, style) + PRIMARY_HORIZONTAL_MARGIN_DP * density);
    }

    private int dp(float value) { return Math.round(value * density); }
    private boolean portrait() { return height > width; }
    boolean topRail() { return usesTopRail(width, height, density, style); }
    float dockInsetDp() { return topRail() ? DOCK_INSET_DP + TOP_RAIL_DOCK_GAP_DP : DOCK_INSET_DP; }
    int gap() { return dp(portrait() ? 8 : 12); }
    float railLeft() { return topRail() ? dp(PRIMARY_HORIZONTAL_MARGIN_DP) : (style.railRight ? width - railWidth() : 0); }
    float railRight() { return topRail() ? Math.max(railLeft() + 1, width - dp(PRIMARY_HORIZONTAL_MARGIN_DP)) : (style.railRight ? width : railWidth()); }
    float railTop() { return topRail() ? dp(4) : (fullscreen ? dp(8) : dp(56)); }
    float railBottom() { return topRail() ? railTop() + topRailHeight() : height - dp(fullscreen ? 56 : 8); }
    float topRailHandleCenterY() { return railBottom() + dp(TOP_RAIL_HANDLE_GAP_DP) + dp(10); }
    float perspectiveHorizon() { return (railTop() + railBottom()) / 2; }
    float railHeight() { return topRail() ? topRailHeight() : Math.max(dp(100), railBottom() - railTop()); }
    float railViewport() { return topRail() ? Math.max(dp(100), railRight() - railLeft()) : railHeight(); }
    float railWidth() { return railWidthFor(width, height, density, style); }
    int railEntries() { return Math.max(1, windowCount); } // N - 1 side cards and one Add card.
    float railGap() { return dp(12); }
    float railBadgeSize() { return topRail() ? topRailHeight() : railCardHeight(); }
    float railItem() { return (topRail() ? topRailCardWidth() : railCardHeight()) + railGap(); }
    private float topRailBaseHeight() {
        return Math.max(dp(72), Math.min(dp(116), Math.round(height * .145f)));
    }
    private float topRailHeight() {
        float base = topRailBaseHeight();
        if (style.cardMode == WorkspaceStyle.CARDS_ICONS) return Math.min(base, dp(56));
        return style.cardMode == WorkspaceStyle.CARDS_COMPACT ? Math.max(dp(58), Math.round(base * .82f)) : base;
    }
    private float topRailCardWidth() {
        float h = topRailHeight();
        if (style.cardMode == WorkspaceStyle.CARDS_ICONS) return h;
        Bounds main = target(0, 0);
        float ratio = main.width() / main.height();
        float maxCardWidth = Math.max(dp(48), railViewport() * .42f);
        return Math.max(dp(40), Math.min(maxCardWidth, h * ratio));
    }
    private float railCardHeight() {
        if(style.cardMode==WorkspaceStyle.CARDS_ICONS)return Math.max(1,Math.min(dp(56),railWidth()-gap()));
        Bounds main=target(0,0);float ratio=main.width()/main.height();
        float available=baseRailWidthFor(width,height,density,style)-gap();
        float slot=railHeight()/Math.min(4,railEntries())-railGap();
        float height=Math.max(1f,Math.min(available/ratio,slot));
        return style.cardMode==WorkspaceStyle.CARDS_COMPACT?Math.max(1,height*.82f):height;
    }
    float clampOffset(float offset) { return RailLayout.clamp(offset, railEntries(), railItem(), railViewport()); }

    Bounds member(Bounds card, int index, int count, float firstWeight, int axis) {
        return PaneLayout.member(card, index, count, firstWeight, axis == 0 ? (portrait() ? 2 : 1) : axis, dp(4));
    }
    Bounds member(Bounds card,int index,java.util.List<Float> weights,int axis) {
        return PaneLayout.member(card,index,weights,axis==0?(portrait()?2:1):axis,dp(4));
    }

    /** Map a whole split card together, so fullscreen/rail previews cannot add gaps per member. */
    static Bounds mapMember(Bounds target, Bounds reference, Bounds member) {
        float scale = Math.min(target.width() / reference.width(), target.height() / reference.height());
        float left = target.left + (target.width() - reference.width() * scale) / 2;
        float top = target.top + (target.height() - reference.height() * scale) / 2;
        return new Bounds(left + (member.left - reference.left) * scale,
                top + (member.top - reference.top) * scale,
                left + (member.right - reference.left) * scale,
                top + (member.bottom - reference.top) * scale);
    }

    static Bounds mapMemberFill(Bounds target, Bounds reference, Bounds member) {
        float scaleX=target.width()/reference.width(),scaleY=target.height()/reference.height();
        return new Bounds(target.left+(member.left-reference.left)*scaleX,
                target.top+(member.top-reference.top)*scaleY,
                target.left+(member.right-reference.left)*scaleX,
                target.top+(member.bottom-reference.top)*scaleY);
    }

    Bounds freeMember(Bounds card,cn.paperfly.workbench.model.WindowPlacement p){
        float left=card.left+p.x*card.width(),top=card.top+p.y*card.height();
        float caption=Math.min(dp(28),card.height()*.07f);
        return new Bounds(left,top+caption,left+card.width()*p.width,Math.max(top+caption+1,top+card.height()*p.height));
    }

    static boolean fitsAtNativeScale(Bounds pane,int canvasWidth,int canvasHeight){
        float extraX=pane.width()-canvasWidth,extraY=pane.height()-canvasHeight;
        return extraX>=0&&extraX<2f&&extraY>=0&&extraY<2f;
    }
    static Bounds fitCanvasAtNativeScale(Bounds pane,int canvasWidth,int canvasHeight){
        return fitsAtNativeScale(pane,canvasWidth,canvasHeight)
                ?centerNativeCanvas(pane,canvasWidth,canvasHeight):fitCanvas(pane,canvasWidth,canvasHeight);
    }

    static Bounds fitPortraitCanvas(Bounds pane,int canvasWidth,int canvasHeight,boolean nativePixels){
        return nativePixels&&pane.width()>=canvasWidth&&pane.height()>=canvasHeight
                ?centerNativeCanvas(pane,canvasWidth,canvasHeight):fitCanvas(pane,canvasWidth,canvasHeight);
    }

    private static Bounds centerNativeCanvas(Bounds pane,int canvasWidth,int canvasHeight){
        float left=Math.round(pane.left+(pane.width()-canvasWidth)/2f);
        float top=Math.round(pane.top+(pane.height()-canvasHeight)/2f);
        return new Bounds(left,top,left+canvasWidth,top+canvasHeight);
    }

    /** Fit the existing canvas without stretching, cropping or changing application configuration. */
    static Bounds fitCanvas(Bounds pane, int canvasWidth, int canvasHeight) {
        float scale = Math.min(pane.width() / canvasWidth, pane.height() / canvasHeight);
        float width = canvasWidth * scale, height = canvasHeight * scale;
        float x = pane.left + (pane.width() - width) / 2, y = pane.top + (pane.height() - height) / 2;
        return new Bounds(x, y, x + width, y + height);
    }

    Bounds target(int slot,float railOffset){
        Bounds result=canvasTarget(slot,railOffset);
        if(slot==0&&!fullscreen&&style.primaryScale<1f){float w=result.width()*style.primaryScale,h=result.height()*style.primaryScale;
            result=new Bounds(result.left+(result.width()-w)/2,result.top+(result.height()-h)/2,result.left+(result.width()+w)/2,result.top+(result.height()+h)/2);}
        return result;
    }
    /** App configuration ignores the display-only scale; aspect ratio still defines the logical canvas. */
    Bounds canvasTarget(int slot,float railOffset){
        Bounds result=leftTarget(slot,railOffset);
        if(slot==0&&dockInset>0)result=new Bounds(result.left,result.top,result.right,Math.max(result.top+1,result.bottom-dockInset));
        if(slot==0&&!fullscreen&&style.aspectRatio>0){float w=Math.min(result.width(),result.height()*style.aspectRatio),h=w/style.aspectRatio;
            result=new Bounds(result.left+(result.width()-w)/2,result.top+(result.height()-h)/2,result.left+(result.width()+w)/2,result.top+(result.height()+h)/2);}
        return !topRail() && style.railRight ? new Bounds(width - result.right, result.top, width - result.left, result.bottom) : result;
    }
    private Bounds leftTarget(int slot, float railOffset) {
        if (slot < 0) throw new IllegalArgumentException("Unknown slot");
        if (topRail()) {
            float mainTop = railBottom() + dp(TOP_RAIL_HANDLE_GAP_DP);
            if (slot == 0) {
                if (fullscreen) return new Bounds(0, mainTop, width, Math.max(mainTop + 1, height));
                float margin = dp(PRIMARY_HORIZONTAL_MARGIN_DP);
                return new Bounds(margin, mainTop, Math.max(margin + 1, width - margin), Math.max(mainTop + 1, height));
            }
            float h = topRailHeight(), w = topRailCardWidth(), item = railItem();
            float x = railLeft() + RailLayout.itemTop(slot - 1, railEntries(), item, railViewport(), railOffset) + railGap() / 2;
            float y = railTop();
            return new Bounds(x, y, x + w, y + h);
        }
        if (fullscreen && slot == 0)
            return new Bounds(fullPrimaryLeft(width, height, density, style), 0, width, height);
        float top = railTop(), gap = gap(), rail = railWidth(), ah = railHeight(),margin=dp(PRIMARY_HORIZONTAL_MARGIN_DP);
        if (slot == 0) {
            return new Bounds(rail+margin,dp(8),Math.max(rail+margin+1,width-margin),Math.max(dp(8)+1,height-dp(8)));
        }
        Bounds main=target(0,0);float ratio=main.width()/main.height();
        float item=railItem(),h=railCardHeight(),w=style.cardMode==WorkspaceStyle.CARDS_ICONS?h:h*ratio,x=(rail+gap-w)/2;
        float y = top + RailLayout.itemTop(slot - 1, railEntries(), item, ah, railOffset)+railGap()/2;
        return new Bounds(x, y, x + w, y + h);
    }
}
