"""Source-level Android RemoteViews layout and provider audit; no APK built."""
import argparse, json, re, xml.etree.ElementTree as ET
from pathlib import Path
A="{http://schemas.android.com/apk/res/android}"
SUPPORTED={"LinearLayout","RelativeLayout","FrameLayout","GridLayout","TextView",
           "ImageView","ImageButton","Button","ProgressBar","Space","ViewStub",
           "AnalogClock","Chronometer","TextClock","ListView","GridView","StackView","AdapterViewFlipper"}
EXPECTED={"CalendarWidget","CompactCalendarWidget","LargeCalendarWidget","PaschaWidget","FastingWidget",
          "UpcomingWidget","GospelWidget","IconWidget","MonthWidget","PatristicWidget","BibleQuoteWidget"}
def dp(s):
    return float(re.fullmatch(r"([0-9.]+)dp",s)[1])
def check(root):
    res=root/"app/src/main/res"
    manifest=ET.parse(root/"app/src/main/AndroidManifest.xml")
    providers={}
    for receiver in manifest.findall(".//receiver"):
        for meta in receiver.findall("meta-data"):
            if meta.get(A+"name")=="android.appwidget.provider":
                name=receiver.get(A+"name").split(".")[-1]
                providers[name]=meta.get(A+"resource").split("/")[-1]
    assert set(providers)==EXPECTED,providers
    layout_names=set()
    report=[]
    for provider,name in providers.items():
        attrs=[]
        for qualifier in ("xml","xml-v31"):
            node=ET.parse(res/qualifier/(name+".xml")).getroot()
            assert node.tag=="appwidget-provider"
            lay=node.get(A+"initialLayout")
            assert lay.startswith("@layout/")
            lname=lay.split("/")[-1];layout_names.add(lname)
            assert (res/"layout"/(lname+".xml")).is_file()
            w,h=dp(node.get(A+"minWidth")),dp(node.get(A+"minHeight"))
            min_w,min_h=dp(node.get(A+"minResizeWidth",node.get(A+"minWidth"))),dp(node.get(A+"minResizeHeight",node.get(A+"minHeight")))
            assert 32<=min_w<=w and 32<=min_h<=h,(provider,qualifier,w,h,min_w,min_h)
            assert node.get(A+"resizeMode")=="horizontal|vertical"
            assert node.get(A+"widgetCategory")=="home_screen"
            assert int(node.get(A+"updatePeriodMillis"))>=1800000
            d={"qualifier":qualifier,"layout":lname,"default_dp":[w,h],"minimum_dp":[min_w,min_h]}
            if qualifier=="xml-v31":
                cells=[int(node.get(A+"targetCellWidth")),int(node.get(A+"targetCellHeight"))]
                assert all(1<=n<=6 for n in cells),provider
                d["target_cells"]=cells
            attrs.append(d)
        report.append({"provider":provider,"variants":attrs})
    # Renderer-selected layouts, including alternatives not initial layouts.
    layouts=[]
    for f in sorted(res.glob("layout*/widget*.xml")):
        node=ET.parse(f).getroot()
        if node.get(A+"id")!="@+id/widget_card" and node.get(A+"id")!="@id/widget_card":
            continue
        assert node.get(A+"layout_width")==node.get(A+"layout_height")=="match_parent",f
        ids=[]
        for child in node.iter():
            assert child.tag in SUPPORTED,(f,child.tag)
            id_=child.get(A+"id")
            if id_: ids.append(id_.split("/")[-1])
        assert len(ids)==len(set(ids)),(f,"duplicate id")
        layouts.append({"layout":str(f.relative_to(res)),"views":sum(1 for _ in node.iter()),"ids":len(ids)})
    for name in layout_names:assert any(row["layout"]=="layout/"+name+".xml" for row in layouts),name
    # All referenced widget layouts and IDs in production Java must exist;
    # Android-generated R is not guessed from prior builds.
    ids={m for f in res.rglob("*.xml") for m in re.findall(r"@\+id/([A-Za-z0-9_]+)",f.read_text(encoding="utf8"))}
    for p in (root/"app/src/main/java/com/shlemko/upckpcalendar").glob("*Widget*.java"):
        text=p.read_text()
        for layout in re.findall(r"R\.layout\.(widget[A-Za-z0-9_]+)",text):
            assert (res/"layout"/(layout+".xml")).exists(),(p,layout)
        for id_ in re.findall(r"R\.id\.(widget[A-Za-z0-9_]+)",text):
            assert id_ in ids,(p,id_)
    return {"providers":len(report),"provider_variants":report,"layout_variants":layouts}
if __name__=="__main__":
    p=argparse.ArgumentParser();p.add_argument("root",nargs="?",default=".",type=Path)
    print(json.dumps(check(p.parse_args().root),ensure_ascii=False,indent=2))
