"""Local GKD snapshot check. Prints no user data and performs no clicks."""
import json, sys, zipfile

def detect(snapshot):
    if snapshot["appId"] != "com.tencent.mm" or ".plugin.appbrand.ui.AppBrandUI" not in snapshot["activityId"]:
        return "wrong screen"
    w,h=snapshot["screenWidth"],snapshot["screenHeight"]
    nodes=[n["attr"] for n in snapshot["nodes"] if n["attr"].get("visibleToUser")]
    def label(a):
        return a.get("text") or a.get("desc") or ""
    labels=set(map(label,nodes))
    if labels & {"跳过","跳过广告","确认还车","立即支付","拍照还车"}:
        return "wait or manual"
    if not {"美团单车","骑行时长"} <= labels:
        return "missing ride markers"
    targets=[a for a in nodes if label(a)=="还车"]
    if len(targets)!=1:
        return "missing or ambiguous"
    a=targets[0]
    if not (0<=a["left"]<a["right"]<=w and a["right"]-a["left"]>w*.6 and h*.6<a["top"]<a["bottom"]<=h):
        return "unexpected layout"
    return "candidate only"

if __name__=="__main__":
    with zipfile.ZipFile(sys.argv[1]) as z:
        data=json.loads(z.read(next(n for n in z.namelist() if n.endswith(".json"))))
    print(detect(data))
    for t in ["跳过","还车","确认还车","立即支付","拍照还车"]:
        extra={"attr":{"visibleToUser":True,"text":t}}
        assert detect(dict(data,nodes=data["nodes"]+[extra]))!="candidate only"
    print("5 negative checks passed")
