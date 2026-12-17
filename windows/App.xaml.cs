using Microsoft.UI.Xaml;using Microsoft.UI.Xaml.Controls;using System.Text.Json;using Windows.Services.Store;using WinRT.Interop;
namespace InvoiceApp{
public partial class App:Application{Window? w;public App(){InitializeComponent();}protected override void OnLaunched(LaunchActivatedEventArgs a){w=new MainWindow();w.Activate();}}
public sealed class MainWindow:Window{readonly WebView2 W=new();public MainWindow(){Content=W;Init();}
 async void Init(){await W.EnsureCoreWebView2Async();var b=new StoreBridge(WindowNative.GetWindowHandle(this));var cw=W.CoreWebView2;
  await cw.AddScriptToExecuteOnDocumentCreatedAsync("""
(()=>{const P={};let n=0;chrome.webview.addEventListener('message',e=>{const m=JSON.parse(e.data),r=P[m.id];if(r){delete P[m.id];r(m.result)}});
const call=(op,arg)=>new Promise((res,rej)=>{const id=++n;P[id]=res;chrome.webview.postMessage(JSON.stringify({id,op,arg}));setTimeout(()=>{if(P[id]){delete P[id];rej(new Error('timeout'))}},180000)});
window.WindowsStoreBilling={getLicense:()=>call('license'),requestPurchase:id=>call('purchase',id)}})();
""");
  cw.WebMessageReceived+=async(s,e)=>{int id=0;string r;try{using var d=JsonDocument.Parse(e.TryGetWebMessageAsString());id=d.RootElement.GetProperty("id").GetInt32();var op=d.RootElement.GetProperty("op").GetString();
    string arg=d.RootElement.TryGetProperty("arg",out var a)&&a.ValueKind==JsonValueKind.String?a.GetString()??"":"";r=op=="purchase"?await b.RequestPurchase(arg):await b.GetLicense();}catch(Exception ex){r=JsonSerializer.Serialize(new{error=ex.Message});}
   cw.PostWebMessageAsString(JsonSerializer.Serialize(new{id,result=r}));};
  cw.SetVirtualHostNameToFolderMapping("app.local",System.IO.Path.Combine(AppContext.BaseDirectory,"web"),Microsoft.Web.WebView2.Core.CoreWebView2HostResourceAccessKind.Allow);
  cw.NewWindowRequested+=(s,e)=>{e.Handled=true;_=Windows.System.Launcher.LaunchUriAsync(new Uri(e.Uri));};
  W.Source=new Uri("https://app.local/index.html");}}
public class StoreBridge{StoreContext ctx=StoreContext.GetDefault();public StoreBridge(IntPtr h){InitializeWithWindow.Initialize(ctx,h);}
 public async Task<string> GetLicense(){var l=await ctx.GetAppLicenseAsync();foreach(var a in l.AddOnLicenses.Values)if(a.IsActive)
  return $"{{\"state\":\"active\",\"expiresAt\":{new DateTimeOffset(a.ExpirationDate).ToUnixTimeMilliseconds()},\"sku\":\"{a.SkuStoreId}\"}}";
  return l.IsTrial?$"{{\"state\":\"trial\",\"expiresAt\":{new DateTimeOffset(l.ExpirationDate).ToUnixTimeMilliseconds()}}}":"{\"state\":\"none\"}";}
 public async Task<string> RequestPurchase(string id){await ctx.RequestPurchaseAsync(id);return await GetLicense();}}}
