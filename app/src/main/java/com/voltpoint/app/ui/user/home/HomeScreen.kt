package com.voltpoint.app.ui.user.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import com.voltpoint.app.ui.components.*
import com.voltpoint.app.ui.charging.duration
import com.voltpoint.app.ui.reservations.money
import com.voltpoint.app.ui.reservations.number
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeState(val loading:Boolean=true,val error:String?=null,val cities:List<City> = emptyList(),
    val city:City?=null,val vehicles:List<Vehicle> = emptyList(),val vehicle:Vehicle?=null,val data:HomeData?=null)
class HomeViewModel(private val c:AppContainer,private val userId:Long):ViewModel() {
    private val _state=MutableStateFlow(HomeState());val state=_state.asStateFlow();private var job:Job?=null
    fun city(city:City){c.userPreferences.setSelectedCityId(city.id);load()}
    fun vehicle(vehicle:Vehicle){c.userPreferences.setPrimaryVehicleId(userId,vehicle.id);load()}
    fun load(){
        job?.cancel();_state.update { it.copy(loading=true,error=null,data=null) }
        job=viewModelScope.launch {
            val cities=c.catalogRepository.cities();val cars=c.vehicleRepository.vehicles()
            if(cities is AppResult.Failure || cars is AppResult.Failure){
                val error=(cities as? AppResult.Failure)?.error?:(cars as AppResult.Failure).error
                _state.update { it.copy(loading=false,error=error.toUserMessage()) };return@launch
            }
            cities as AppResult.Success;cars as AppResult.Success
            val city=cities.value.firstOrNull { it.id==c.userPreferences.selectedCityId() }?:cities.value.firstOrNull()
            val vehicle=cars.value.firstOrNull { it.id==c.userPreferences.primaryVehicleId(userId) }?:cars.value.singleOrNull()
            if(city!=null)c.userPreferences.setSelectedCityId(city.id)
            c.userPreferences.setPrimaryVehicleId(userId,vehicle?.id)
            _state.update { it.copy(cities=cities.value,city=city,vehicles=cars.value,vehicle=vehicle) }
            if(city==null){_state.update { it.copy(loading=false) };return@launch}
            when(val r=c.adminDataRepository.home(city.id,vehicle?.id)){
                is AppResult.Success->_state.update { it.copy(loading=false,data=r.value) }
                is AppResult.Failure->_state.update { it.copy(loading=false,error=r.error.toUserMessage()) }
            }
        }
    }
    companion object{fun factory(c:AppContainer,id:Long)=viewModelFactory{initializer{HomeViewModel(c,id)}}}
}

@Composable
fun UserHomeScreen(user:User,onSession:(Long)->Unit,onReservation:(Long)->Unit,onStation:(Long)->Unit,
    onStations:()->Unit,onVehicles:()->Unit,onBookings:()->Unit,onHistory:()->Unit){
    val c=LocalAppContainer.current;val vm:HomeViewModel=viewModel(factory=HomeViewModel.factory(c,user.id))
    val s by vm.state.collectAsStateWithLifecycle();LaunchedEffect(Unit){vm.load()}
    VpScreen("Головна"){padding->
        LazyColumn(Modifier.padding(padding).fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            item{Text("Вітаємо, ${user.name}",style=MaterialTheme.typography.titleMedium)
                VpSecondaryButton("Оновити",vm::load,enabled=!s.loading)}
            s.error?.let{item{MessageBanner(it,MessageKind.Error)}}
            if(s.loading)item{FullScreenLoading(Modifier.height(100.dp))}
            else{
                item{VpDropdownField("Місто",s.cities,s.city,{it.name},vm::city)
                    if(s.cities.isEmpty())Text("Активних міст у каталозі немає")}
                item{VpCard{
                    Text("Основний автомобіль",style=MaterialTheme.typography.titleMedium)
                    if(s.vehicles.isEmpty())Text("Додайте автомобіль у профілі")
                    else VpDropdownField("Автомобіль",s.vehicles,s.vehicle,{it.title},vm::vehicle)
                    s.vehicle?.let{LabeledValue("Роз'єм",it.connectorType.displayName);LabeledValue("Ємність","${number(it.batteryCapacityKwh)} кВт·год")}
                    VpSecondaryButton("Мої автомобілі",onVehicles)
                }}
                s.data?.let{data->
                    item{VpCard{
                        Text("Активне заряджання",style=MaterialTheme.typography.titleMedium)
                        val active=data.active
                        if(active==null)Text("Активного сеансу немає")else{
                            Text(active.stationName);LabeledValue("Заряд","${number(active.currentSoc,1)}% → ${number(active.targetSoc)}%")
                            LabeledValue("Вартість",money(active.currentCost));VpPrimaryButton("До сеансу",{onSession(active.id)})
                        }
                    }}
                    item{VpCard{
                        Text("Найближче бронювання",style=MaterialTheme.typography.titleMedium)
                        val next=data.next
                        if(next==null)Text("Майбутніх бронювань немає")else{
                            Text(next.stationName);Text(next.vehicleName);LabeledValue("Початок",Formatters.dateTime(next.startAt))
                            VpPrimaryButton("Деталі бронювання",{onReservation(next.id)})
                        }
                        VpSecondaryButton("Усі бронювання",onBookings)
                    }}
                    item{VpCard{
                        val stats=data.statistics
                        Text("Поточний місяць",style=MaterialTheme.typography.titleMedium)
                        LabeledValue("Завершених сеансів",stats.sessionCount.toString());LabeledValue("Споживання","${number(stats.totalEnergyKwh,3)} кВт·год")
                        LabeledValue("Симульовані витрати",money(stats.totalCost));LabeledValue("Середня змодельована тривалість",duration(stats.averageSimulatedSeconds))
                        VpSecondaryButton("Історія та статистика",onHistory)
                    }}
                    item{Text(if(s.vehicle==null)"Доступні станції міста" else "Доступні станції для основного авто",style=MaterialTheme.typography.titleMedium)}
                    if(data.stations.isEmpty())item{Text("Зараз немає доступних станцій за цим вибором")}
                    items(data.stations,key={it.id}){station->VpCard{
                        Text(station.name,style=MaterialTheme.typography.titleMedium);Text(station.address)
                        LabeledValue("Вільних портів",station.portsFree.toString());LabeledValue("Тарифи",Formatters.priceRange(station.minPrice,station.maxPrice))
                        VpSecondaryButton("Деталі станції",{onStation(station.id)})
                    }}
                }
                item{VpPrimaryButton("Каталог станцій",onStations)}
            }
        }
    }
}
