package com.voltpoint.app.ui.admin.insights

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.ui.components.*
import com.voltpoint.app.ui.charging.duration
import com.voltpoint.app.ui.reservations.*
import java.math.BigDecimal
import java.time.format.DateTimeFormatter

@Composable
private fun DailyChart(title:String,unit:String,points:List<DailyPoint>,value:(DailyPoint)->BigDecimal) {
    val color=MaterialTheme.colorScheme.primary; val axis=MaterialTheme.colorScheme.outline
    val textColor=MaterialTheme.colorScheme.onSurface
    VpCard {
        Text(title,style=MaterialTheme.typography.titleMedium)
        Text("$unit · дата завершення сеансу (Київ)",style=MaterialTheme.typography.bodySmall)
        if(points.isEmpty() || points.all { value(it).signum()==0 }) Text("За період немає ненульових значень")
        else Canvas(Modifier.fillMaxWidth().height(210.dp)) {
            val left=70.dp.toPx(); val right=size.width-10.dp.toPx(); val top=18.dp.toPx(); val bottom=size.height-32.dp.toPx()
            val max=points.maxOf { value(it).toDouble() }.coerceAtLeast(0.0001)
            val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=11.dp.toPx(); this.color=android.graphics.Color.argb(
                (textColor.alpha*255).toInt(),(textColor.red*255).toInt(),(textColor.green*255).toInt(),(textColor.blue*255).toInt()) }
            drawLine(axis,Offset(left,top),Offset(left,bottom)); drawLine(axis,Offset(left,bottom),Offset(right,bottom))
            for(i in 0..2) {
                val y=bottom-(bottom-top)*i/2
                drawContext.canvas.nativeCanvas.drawText(number(BigDecimal.valueOf(max*i/2),1),0f,y,paint)
            }
            val step=(right-left)/points.size
            points.forEachIndexed { i,p ->
                val h=((value(p).toDouble()/max)*(bottom-top)).toFloat()
                drawRect(color,Offset(left+i*step+step*0.15f,bottom-h),androidx.compose.ui.geometry.Size(step*0.7f,h))
            }
            val indices=listOf(0,points.size/2,points.lastIndex).distinct()
            indices.forEach { i ->
                val label=points[i].date.format(DateTimeFormatter.ofPattern("dd.MM"))
                val x=(left+(i+0.5f)*step-paint.measureText(label)/2).coerceIn(left,right-paint.measureText(label))
                drawContext.canvas.nativeCanvas.drawText(label,x,size.height-6.dp.toPx(),paint)
            }
        }
    }
}

@Composable
fun AdminOverviewScreen(actions:@Composable RowScope.()->Unit,onActive:()->Unit) {
    val c=LocalAppContainer.current; val vm:DashboardViewModel=viewModel(factory=DashboardViewModel.factory(c))
    val s by vm.state.collectAsStateWithLifecycle(); LaunchedEffect(Unit){vm.load()}
    VpScreen("Огляд",actions=actions){padding->
        LazyColumn(Modifier.padding(padding).fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            item { VpSecondaryButton("Оновити",vm::load,enabled=!s.loading) }
            s.error?.let { item { MessageBanner(it,MessageKind.Error) } }
            if(s.loading)item { FullScreenLoading(Modifier.height(120.dp)) }
            else s.data?.let { data ->
                item { VpCard {
                    val labels=mapOf("stations_total" to "Станцій усього","stations_active" to "Активних станцій","ports_total" to "Портів",
                        "users_total" to "Клієнтів","users_active" to "Активних клієнтів","sessions_active" to "Активних сеансів",
                        "reservations_total" to "Бронювань усього","reservations_open" to "Чинних бронювань")
                    labels.forEach { (key,label)->LabeledValue(label,data.counts[key]?.toString()?:"—") }
                    LabeledValue("Симульовані оплати за місяць",money(data.monthPaid))
                    VpPrimaryButton("Активні сеанси",onActive)
                } }
                item { VpCard {
                    Text("Технічний стан портів",style=MaterialTheme.typography.titleMedium)
                    mapOf("operational" to "Справні","maintenance" to "Обслуговування","out_of_service" to "Несправні","inactive" to "Деактивовані").forEach {
                        (key,label)->LabeledValue(label,data.states[key]?.toString()?:"—") }
                } }
                item { VpCard {
                    Text("Розподіл за містами",style=MaterialTheme.typography.titleMedium)
                    if(data.cities.isEmpty())Text("Міст у базі немає")
                    data.cities.forEach { LabeledValue(it.name,"${it.stations} станцій · ${it.ports} портів") }
                } }
                item { DailyChart("Споживання за тиждень","кВт·год",data.week){it.energy} }
                item { Text("Стан на ${Formatters.dateTime(data.now)}",style=MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
fun AdminAnalyticsScreen(actions:@Composable RowScope.()->Unit) {
    val c=LocalAppContainer.current; val vm:AnalyticsViewModel=viewModel(factory=AnalyticsViewModel.factory(c))
    val s by vm.state.collectAsStateWithLifecycle(); LaunchedEffect(Unit){vm.load()}
    VpScreen("Аналітика",actions=actions){padding->
        LazyColumn(Modifier.padding(padding).fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            item {
                Text("Від / до включно (Київ)"); BookingDateField(s.query.from,{vm.query(s.query.copy(from=it))})
                BookingDateField(s.query.to,{vm.query(s.query.copy(to=it))})
                VpDropdownField<City?>("Місто",listOf(null)+s.cities,s.cities.firstOrNull { it.id==s.query.cityId },{it?.name?:"Усі міста"},
                    {vm.query(s.query.copy(cityId=it?.id,stationId=null))},selectedLabel=if(s.query.cityId==null)"Усі міста" else null)
                val options=s.stations.filter { s.query.cityId==null || it.cityId==s.query.cityId }
                VpDropdownField<StationSummary?>("Станція",listOf(null)+options,options.firstOrNull { it.id==s.query.stationId },{it?.name?:"Усі станції"},
                    {vm.query(s.query.copy(stationId=it?.id))},selectedLabel=if(s.query.stationId==null)"Усі станції" else null)
                s.filtersError?.let { MessageBanner(it,MessageKind.Error); VpSecondaryButton("Оновити фільтри",vm::filters) }
                VpSecondaryButton("Оновити аналітику",vm::load,enabled=!s.loading)
            }
            s.error?.let { item { MessageBanner(it,MessageKind.Error) } }
            if(s.loading)item { FullScreenLoading(Modifier.height(120.dp)) }
            else s.data?.let { data ->
                item { VpCard {
                    val a=data.summary
                    LabeledValue("Завершених",a.completed.toString()); LabeledValue("Перерваних",a.terminated.toString())
                    LabeledValue("Енергія від станцій","${number(a.energy,3)} кВт·год"); LabeledValue("Симульовані оплати",money(a.paid))
                    LabeledValue("Середня змодельована тривалість",duration(a.simulatedSeconds)); LabeledValue("Середній фактичний час",duration(a.realSeconds))
                    LabeledValue("Календарна зайнятість портів","${number(a.utilization,3)}%")
                    if(a.missingPayments>0)MessageBanner("Сеансів з оплатою в процесі узгодження: ${a.missingPayments}",MessageKind.Info)
                    if(a.completed+a.terminated==0)Text("За вибраний період завершених сеансів немає")
                } }
                item { DailyChart("Динаміка оплат","грн",data.daily){it.paid} }
                item { DailyChart("Динаміка споживання","кВт·год",data.daily){it.energy} }
                item { Text("Рейтинг станцій",style=MaterialTheme.typography.titleMedium) }
                if(data.stations.isEmpty())item { Text("Записів для рейтингу немає") }
                items(data.stations,key={"station-${it.key}"}) { row-> VpCard {
                    Text(row.label); LabeledValue("Сеансів",row.count.toString()); LabeledValue("Енергія","${number(row.energy)} кВт·год"); LabeledValue("Оплати",money(row.paid))
                } }
                item { VpCard { Text("Типи роз'ємів",style=MaterialTheme.typography.titleMedium)
                    if(data.connectors.isEmpty())Text("Даних немає")
                    data.connectors.forEach { row-> LabeledValue(ConnectorType.fromApi(row.key).displayName,"${row.count} сеансів · ${number(row.energy)} кВт·год · ${money(row.paid)}") }
                } }
                item { Text("Завантаженість портів",style=MaterialTheme.typography.titleMedium)
                    Text("Фактичний час зайнятості / час існування порту в періоді до поточного моменту. Графік роботи й історія деактивацій не моделюються.",style=MaterialTheme.typography.bodySmall) }
                if(data.ports.isEmpty())item { Text("Портів за фільтрами немає") }
                items(data.ports,key={"port-${it.id}"}) { p-> VpCard {
                    Text("${p.station} · №${p.number}"); LabeledValue("Зайнятість","${number(p.percent,3)}%")
                    LabeledValue("Зайнято фактично",duration(p.occupied)); LabeledValue("Період спостереження",duration(p.observed))
                } }
            }
        }
    }
}

@Composable
fun AdminClientsScreen(actions:@Composable RowScope.()->Unit,onOpen:(Long)->Unit) {
    val c=LocalAppContainer.current; val vm:ClientsViewModel=viewModel(factory=ClientsViewModel.factory(c))
    val s by vm.state.collectAsStateWithLifecycle(); var search by remember { mutableStateOf(s.search) }; LaunchedEffect(Unit){vm.load()}
    val statuses=mapOf("all" to "Усі","active" to "Активні","blocked" to "Заблоковані")
    VpScreen("Клієнти",actions=actions){padding->
        LazyColumn(Modifier.padding(padding).fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            item { VpTextField(search,{search=it.take(100)},"Ім'я або email"); VpSecondaryButton("Знайти",{vm.filter(search,s.status)})
                VpDropdownField("Статус",statuses.keys.toList(),s.status,{statuses[it].orEmpty()},{vm.filter(search,it)})
                VpSecondaryButton("Оновити",{vm.load()},enabled=!s.loading && !s.more) }
            s.error?.let { item { MessageBanner(it,MessageKind.Error) } }
            if(s.loading)item { FullScreenLoading(Modifier.height(100.dp)) }
            else {
                if(s.items.isEmpty())item { Text("Користувачів за цими фільтрами не знайдено") }
                items(s.items,key={it.id}) { user->VpCard {
                    Text(user.name,style=MaterialTheme.typography.titleMedium); Text(user.email)
                    Text(if(user.role=="ADMIN")"Адміністратор" else if(user.active)"Активний клієнт" else "Клієнт заблокований")
                    VpSecondaryButton("Деталі",{onOpen(user.id)})
                } }
                if(s.items.size<s.total)item { VpSecondaryButton("Завантажити ще",{vm.load(true)},loading=s.more) }
            }
        }
    }
}

@Composable
fun ClientDetailScreen(id:Long,adminId:Long,onBack:()->Unit) {
    val c=LocalAppContainer.current; val vm:ClientViewModel=viewModel(factory=ClientViewModel.factory(c,id))
    val s by vm.state.collectAsStateWithLifecycle(); LaunchedEffect(Unit){vm.load()}
    VpScreen("Користувач №$id",onBack=onBack){padding->
        LazyColumn(Modifier.padding(padding).fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            s.error?.let { item { MessageBanner(it,MessageKind.Error) } }
            if(s.loading)item { FullScreenLoading(Modifier.height(120.dp)) }
            else s.data?.let { user->
                item { VpCard {
                    LabeledValue("Ім'я",user.name); LabeledValue("Email",user.email)
                    LabeledValue("Роль",if(user.role=="ADMIN")"Адміністратор" else "Користувач")
                    LabeledValue("Статус",if(user.active)"Активний" else "Заблокований")
                    LabeledValue("Зареєстровано",Formatters.dateTime(user.created))
                    LabeledValue("Автомобілів",user.vehicles?.toString()?:"—"); LabeledValue("Бронювань",user.reservations?.toString()?:"—")
                    LabeledValue("Сеансів",user.sessions?.toString()?:"—")
                } }
                if(user.role=="USER" && user.id!=adminId)item {
                    VpSecondaryButton(if(user.active)"Заблокувати" else "Розблокувати",{vm.confirm(true)},loading=s.saving,destructive=user.active)
                }
            }
            item { VpSecondaryButton("Оновити",vm::load,enabled=!s.loading && !s.saving) }
        }
    }
    if(s.confirm)s.data?.let { user->ConfirmDialog(if(user.active)"Заблокувати користувача?" else "Розблокувати користувача?",
        user.name,if(user.active)"Заблокувати" else "Розблокувати",vm::toggle,{vm.confirm(false)},destructive=user.active) }
}
