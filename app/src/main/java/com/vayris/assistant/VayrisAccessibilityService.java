package com.vayris.assistant;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Bundle;
import java.util.List;
import java.util.Locale;

public class VayrisAccessibilityService extends AccessibilityService {
 public static volatile VayrisAccessibilityService instance;
 @Override public void onServiceConnected(){
  super.onServiceConnected();instance=this;
  AccessibilityServiceInfo info=getServiceInfo();
  if(info!=null){info.eventTypes=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED|AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;info.feedbackType=AccessibilityServiceInfo.FEEDBACK_GENERIC;info.flags=AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS|AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;info.notificationTimeout=120;setServiceInfo(info);}
 }
 @Override public void onAccessibilityEvent(AccessibilityEvent event){}
 @Override public void onInterrupt(){}
 @Override public void onDestroy(){if(instance==this)instance=null;super.onDestroy();}
 public boolean execute(String action,String value){
  try{
   if("BACK".equals(action))return performGlobalAction(GLOBAL_ACTION_BACK);
   if("HOME".equals(action))return performGlobalAction(GLOBAL_ACTION_HOME);
   AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null)return false;
   if("UP".equals(action)||"DOWN".equals(action)){
    return scrollNode(root,"UP".equals(action)?AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD.getId():AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD.getId());
   }
   if("TYPE".equals(action)){
    AccessibilityNodeInfo focus=findFocusedEditable(root);if(focus==null)return false;
    Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,value);
    return focus.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args);
   }
   if("CLICK".equals(action)){
    List<AccessibilityNodeInfo> nodes=root.findAccessibilityNodeInfosByText(value);
    if(nodes==null)return false;
    for(AccessibilityNodeInfo node:nodes){AccessibilityNodeInfo n=node;while(n!=null){if(n.isClickable())return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);n=n.getParent();}}
   }
  }catch(Exception ignored){}
  return false;
 }
 boolean scrollNode(AccessibilityNodeInfo node,int action){if(node==null)return false;if(node.isScrollable()&&node.performAction(action))return true;for(int i=0;i<node.getChildCount();i++){if(scrollNode(node.getChild(i),action))return true;}return false;}\n AccessibilityNodeInfo findFocusedEditable(AccessibilityNodeInfo node){
  if(node==null)return null;if(node.isFocused()&&node.isEditable())return node;
  for(int i=0;i<node.getChildCount();i++){AccessibilityNodeInfo found=findFocusedEditable(node.getChild(i));if(found!=null)return found;}
  return null;
 }
}
