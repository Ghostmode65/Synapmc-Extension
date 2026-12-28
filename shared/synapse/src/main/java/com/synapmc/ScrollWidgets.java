package com.synapmc;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.joml.Matrix3x2d;
import org.joml.Vector2d;

/** Screen-owned native controls rendered and dispatched in scrolling content coordinates. */
public final class ScrollWidgets {
    private record Widget(Object helper,boolean textInput) {}
    private final ScrollingFrame frame;
    private final List<Widget> widgets=new CopyOnWriteArrayList<>();

    ScrollWidgets(ScrollingFrame frame) { this.frame=frame; }

    public Object create(String factory,Object... args) {
        Object screen=frame.widgetScreen();
        Object helper=ScriptApiAccess.call(screen,new String[]{factory},args);
        if (helper==null) throw new UnsupportedOperationException(factory+" is unavailable in this JsMacros core");
        boolean textInput=factory.equals("addTextInput");
        ScriptApiAccess.call(screen,new String[]{textInput ? "removeTextInput":"removeButton"},helper);
        if (!(helper instanceof ScrollWidgetAccess access)) throw new IllegalStateException("Scrolling widget mixin is unavailable");
        access.synapmc$setWidgetFrame(frame);
        widgets.add(new Widget(helper,textInput));
        return helper;
    }

    public List<Object> list(boolean textInputs) {
        return widgets.stream().filter(widget->widget.textInput==textInputs).map(Widget::helper).toList();
    }
    public List<Object> ordered() {
        return widgets.stream().map(Widget::helper).sorted(java.util.Comparator.comparingInt(DrawTextHits::zIndex)).toList();
    }
    public boolean contains(Object helper) { return widgets.stream().anyMatch(widget->widget.helper==helper); }
    public void remove(Object helper) {
        if (!widgets.removeIf(widget->widget.helper==helper)) return;
        ScrollWidgetInput.removed(helper);
        ((ScrollWidgetAccess)helper).synapmc$setWidgetFrame(null);
    }
    public void clear() { for (Object helper:ordered()) remove(helper); }
    public void tick() {
        for (Widget widget:widgets) if (widget.textInput) ScriptApiAccess.call(raw(widget.helper),new String[]{"tick","method_1865"});
    }

    public void render(Object context,Matrix3x2d viewport,float delta) {
        if (widgets.isEmpty()) return;
        ScrollWidgetInput.rendered(frame,viewport);
        Vector2d mouse=ScrollInput.cursor();
        Vector2d local=mouse==null ? null:ScrollWidgetInput.local(frame,viewport,mouse);
        int mouseX=local==null ? Integer.MIN_VALUE:(int)Math.floor(local.x);
        int mouseY=local==null ? Integer.MIN_VALUE:(int)Math.floor(local.y);
        for (Object helper:ordered())
            GuiTransforms.invoke(helper,new String[]{"extractRenderState","method_25394","render"},context,mouseX,mouseY,delta);
    }

    static Object raw(Object helper) { return ScriptApiAccess.call(helper,new String[]{"getRaw"}); }
    static boolean usable(Object helper) {
        Object raw=raw(helper);
        return raw!=null && !Boolean.FALSE.equals(ScriptApiAccess.field(raw,"visible","field_22764"))
            && !Boolean.FALSE.equals(ScriptApiAccess.field(raw,"active","field_22763"));
    }
    static boolean over(Object helper,double x,double y) {
        return usable(helper) && x>=UiLayout.start(helper,true) && y>=UiLayout.start(helper,false)
            && x<UiLayout.start(helper,true)+UiLayout.size(helper,true)
            && y<UiLayout.start(helper,false)+UiLayout.size(helper,false);
    }
    static void focus(Object helper,boolean value) {
        if (helper!=null) ScriptApiAccess.call(raw(helper),new String[]{"setFocused","method_25365"},value);
    }

    /** Bridges the numeric legacy input API and Reloaded's immutable event API. */
    static boolean mouse(Object helper,String action,double x,double y,int button,int modifiers,double dx,double dy) {
        Object raw=raw(helper);
        String mapped=switch (action) { case "mouseClicked" -> "method_25402"; case "mouseReleased" -> "method_25406"; default -> "method_25403"; };
        Object result=action.equals("mouseDragged") ? ScriptApiAccess.call(raw,new String[]{action,mapped},x,y,button,dx,dy)
            :ScriptApiAccess.call(raw,new String[]{action,mapped},x,y,button);
        if (result!=null) return Boolean.TRUE.equals(result);
        for (Method method:raw.getClass().getMethods()) {
            if (!method.getName().equals(action)) continue;
            Class<?>[] parameters=method.getParameterTypes();
            if (parameters.length==0 || parameters[0].isPrimitive()) continue;
            try {
                Class<?> info=parameters[0].getMethod("buttonInfo").getReturnType();
                Object event=parameters[0].getConstructor(double.class,double.class,info)
                    .newInstance(x,y,info.getConstructor(int.class,int.class).newInstance(button,modifiers));
                return Boolean.TRUE.equals(method.invoke(raw,action.equals("mouseClicked") ? new Object[]{event,false}
                    :action.equals("mouseDragged") ? new Object[]{event,dx,dy}:new Object[]{event}));
            } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot dispatch native widget mouse input",error); }
        }
        return false;
    }
    static boolean key(Object helper,int key,int scan,int modifiers,Object event,boolean release) {
        return Boolean.TRUE.equals(event==null
            ? ScriptApiAccess.call(raw(helper),new String[]{release ? "keyReleased":"keyPressed",release ? "method_16803":"method_25404"},key,scan,modifiers)
            : ScriptApiAccess.call(raw(helper),new String[]{release ? "keyReleased":"keyPressed"},event));
    }
    static boolean character(Object helper,int codepoint,int modifiers,Object event) {
        if (event!=null) return Boolean.TRUE.equals(ScriptApiAccess.call(raw(helper),new String[]{"charTyped"},event));
        boolean handled=false;
        for (char character:Character.toChars(codepoint))
            handled|=Boolean.TRUE.equals(ScriptApiAccess.call(raw(helper),new String[]{"charTyped","method_25400"},character,modifiers));
        return handled;
    }
}
