/*
 * 类型接口在题目给出的后端 API 列表中没有提供。
 * 因此优先尝试 /type/*，接口不可用时使用可视化演示数据。
 * 后续后端补齐接口后，无需修改页面结构。
 */
let typePieChart,typeRatingChart,scatterChart,stackChart;
const demoTypes=["动作","剧情","喜剧","科幻","爱情","动画","惊悚","纪录片"];
function initTypeCharts(){typePieChart=echarts.init($("#typePieChart"));typeRatingChart=echarts.init($("#typeRatingChart"));scatterChart=echarts.init($("#scatterChart"));stackChart=echarts.init($("#stackChart"))}
async function getTypeData(){
    const demo={
        distribution:demoTypes.map((x,i)=>({name:x,value:[32,28,24,20,18,15,13,9][i]})),
        rating:demoTypes.map((x,i)=>({name:x,value:[7.5,7.8,7.2,8.0,7.6,8.3,7.1,8.1][i]})),
        scatter:demoTypes.map((x,i)=>({name:x,data:[[6.5+i*.18,45+i*12]]})),
        stack:demoTypes.slice(0,5).map((x,i)=>({name:x,a:20+i*4,b:14+i*3,c:9+i*2}))
    };
    try{
        const distribution=await request("/type/distribution");
        const rating=await request("/type/rating");
        return {distribution,rating,scatter:demo.scatter,stack:demo.stack};
    }catch(e){
        return demo;
    }
}
async function loadTypePage(){
    const d=await getTypeData();
    typePieChart.setOption({animationDuration:800,tooltip:{trigger:"item"},legend:{bottom:0,textStyle:{color:"#94a3b8"}},series:[{type:"pie",radius:["42%","70%"],data:d.distribution,color:ECHARTS_COLORS,itemStyle:{borderColor:"#111633",borderWidth:3},label:{color:"#c9d1d9"},emphasis:{scale:true}}]});
    typeRatingChart.setOption({animationDuration:800,tooltip:{trigger:"axis"},grid:{left:50,right:20,top:25,bottom:35},xAxis:{type:"category",data:d.rating.map(x=>x.name),axisLabel:{color:"#94a3b8"}},yAxis:{type:"value",min:0,max:10,axisLabel:{color:"#94a3b8"}},series:[{type:"bar",data:d.rating.map(x=>Number(x.value)||0),barMaxWidth:28,itemStyle:{borderRadius:[5,5,0,0],color:new echarts.graphic.LinearGradient(0,0,0,1,[{offset:0,color:"#7c3aed"},{offset:1,color:"rgba(124,58,237,.2)"}])},emphasis:{focus:"series"}}]});
    const scatterData=[];d.scatter.forEach(x=>{(x.data||[]).forEach(p=>scatterData.push({value:p,name:x.name}))});
    scatterChart.setOption({animationDuration:800,tooltip:{trigger:"item",formatter:p=>`${p.data.name}<br/>评分：${p.value[0]}<br/>热度：${p.value[1]}`},grid:{left:50,right:20,top:25,bottom:35},xAxis:{name:"评分",type:"value",min:5,max:10,axisLabel:{color:"#94a3b8"}},yAxis:{name:"热度",type:"value",axisLabel:{color:"#94a3b8"}},series:[{type:"scatter",data:scatterData,symbolSize:16,itemStyle:{color:"#f59e0b",shadowBlur:12,shadowColor:"rgba(245,158,11,.5)"},emphasis:{scale:true}}]});
    const names=d.stack.map(x=>x.name);stackChart.setOption({animationDuration:800,tooltip:{trigger:"axis"},legend:{top:0,textStyle:{color:"#94a3b8"}},grid:{left:45,right:20,top:45,bottom:35},xAxis:{type:"category",data:names,axisLabel:{color:"#94a3b8"}},yAxis:{type:"value",axisLabel:{color:"#94a3b8"}},series:[{name:"评论",type:"bar",stack:"total",data:d.stack.map(x=>x.a),itemStyle:{color:"#3b82f6"}},{name:"热度",type:"bar",stack:"total",data:d.stack.map(x=>x.b),itemStyle:{color:"#7c3aed"}},{name:"评分权重",type:"bar",stack:"total",data:d.stack.map(x=>x.c),itemStyle:{color:"#f59e0b"}}]});
    updateTime();
}
window.addEventListener("resize",()=>[typePieChart,typeRatingChart,scatterChart,stackChart].forEach(c=>c&&c.resize()));
document.addEventListener("DOMContentLoaded",async()=>{showLoading();initTypeCharts();await loadTypePage();hideLoading();startAutoRefresh(loadTypePage)});
