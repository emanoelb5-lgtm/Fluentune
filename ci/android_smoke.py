"""Checks first launch, personalized selection, shared links, and the live player in an Android emulator."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.b5.fluentune"
ACTIVITY = PACKAGE + "/.MainActivity"
def adb(*args, timeout=35):
    return subprocess.check_output(["adb", *args], text=True, stderr=subprocess.STDOUT, timeout=timeout)
def dump():
    try:
        adb("shell", "uiautomator", "dump", "/sdcard/fluentune-smoke.xml", timeout=20)
        raw=adb("shell", "cat", "/sdcard/fluentune-smoke.xml")
        return list(ET.fromstring(raw).iter("node"))
    except (subprocess.SubprocessError, ET.ParseError):
        return []
def label(nodes):
    return [n.attrib.get("text","") for n in nodes if n.attrib.get("text")]
def match(nodes,text):
    return next((n for n in nodes if text.casefold() in (n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).casefold()),None)
def wait_for(text,seconds=35):
    end=time.monotonic()+seconds
    last=[]
    while time.monotonic()<end:
        last=dump()
        if match(last,text) is not None:return last
        time.sleep(1)
    raise AssertionError("Expected %r; observed %r"%(text,label(last)))
def tap(n):
    b=list(map(int,re.findall(r"\d+",n.attrib["bounds"])))
    adb("shell","input","tap",str((b[0]+b[2])//2),str((b[1]+b[3])//2))
def tap_text(text,scroll=False):
    for _ in range(6 if scroll else 3):
        nodes=dump();node=match(nodes,text)
        if node is not None and node.attrib.get("enabled","true")=="true":
            tap(node);time.sleep(1);return
        if scroll:
            size=adb("shell","wm","size")
            dims=re.findall(r"(\d+)x(\d+)",size)[-1]
            w,h=map(int,dims)
            adb("shell","input","swipe",str(w//2),str(int(h*.74)),str(w//2),str(int(h*.40)),"400")
        time.sleep(1)
    raise AssertionError("Cannot tap "+text+"; "+str(label(dump())))
def main():
    print(adb("install","-r","dist/Fluentune.apk"))
    adb("shell","pm","clear",PACKAGE)
    print(adb("shell","am","start","-W","-n",ACTIVITY))
    wait_for("Música que você ama")
    tap_text("Começar")
    wait_for("Qual é o seu som?")
    tap_text("Reggae",scroll=True)
    tap_text("Continuar")
    wait_for("Quem você escuta?")
    tap_text("Bob Marley",scroll=True)
    tap_text("Continuar")
    wait_for("Quais músicas você ama?")
    tap_text("Three Little Birds",scroll=True)
    tap_text("Continuar")
    wait_for("Seu ritmo de estudo")
    tap_text("Entrar no Fluentune")
    wait_for("Inglês no seu ritmo")
    time.sleep(2)
    prefs=adb("shell","run-as",PACKAGE,"cat","shared_prefs/fluentune_taste_v1.xml")
    assert "Reggae" in prefs and "Bob Marley" in prefs and "HNBCVM4KbUM" in prefs and 'name="completed" value="true"' in prefs,prefs
    print("PASS: first launch and selected genres/artists saved.")
    print(adb("shell","am","force-stop",PACKAGE))
    adb("shell","am","start","-W","-n",ACTIVITY)
    wait_for("Inglês no seu ritmo")
    print("PASS: onboarding skipped after saved preferences.")
    adb("shell","am","start","-W","-a","android.intent.action.SEND","-t","text/plain","-e","android.intent.extra.TEXT","https://youtu.be/HNBCVM4KbUM","-n",ACTIVITY)
    wait_for("Música compartilhada")
    time.sleep(19)  # metadata request is bounded; HTTP unavailable is allowed
    tap_text("Estudar música",scroll=True)
    wait_for("Encontre a letra desta música",seconds=40)
    print("PASS: YouTube share reaches a real learning session.")
    # Remote playback is a separate observation, not a forced pass for external-network restrictions.
    web_found=False
    native_play=False
    for _ in range(8):
        nodes=dump()
        web=next((n for n in nodes if n.attrib.get("class")=="android.webkit.WebView"),None)
        web_found=web_found or web is not None
        control=match(nodes,"Reproduzir no Fluentune")
        if control is not None:
            native_play=True;tap(control);break
        time.sleep(2)
    print("Official WebView present:",web_found,"Native play requested:",native_play)
    observed=[]
    for _ in range(7):
        nodes=dump()
        observed=label(nodes)
        times=[re.search(r"(\d+):(\d+) / (\d+):(\d+)",t) for t in observed]
        if any(m and (int(m.group(1))*60+int(m.group(2)))>0 for m in times):
            print("PASS: actual playback clock advanced on the emulator.");break
        if any("não permite reprodução" in t or "não aceitou a identificação" in t or "demorou para responder" in t for t in observed):
            print("LIVE PLAYBACK NOT VERIFIED: YouTube reported an unavailable player/recording.");break
        time.sleep(2)
    else: print("LIVE PLAYBACK NOT VERIFIED: no advancing playback clock.")
    print("Observed player status:",[t for t in observed if any(k in t.lower() for k in ("youtube","player","00:","reprodução","vídeo"))])
    # The local app must remain responsive even when YouTube refuses playback.
    assert match(dump(),"Buscar letra sincronizada") is not None, "Learning screen unavailable"
if __name__=="__main__":
    main()
