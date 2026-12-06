package com.voltpoint.app.ui.admin.insights
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.voltpoint.app.core.*
import com.voltpoint.app.domain.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DashboardState(val loading: Boolean=true,val error: String?=null,val data: DashboardData?=null)
class DashboardViewModel(private val c: AppContainer):ViewModel() {
    private val _state=MutableStateFlow(DashboardState()); val state=_state.asStateFlow()
    fun load() { _state.update { it.copy(loading=true,error=null) }; viewModelScope.launch {
        when(val r=c.adminDataRepository.dashboard()) {
            is AppResult.Success->_state.value=DashboardState(false,data=r.value)
            is AppResult.Failure->_state.update { it.copy(loading=false,error=r.error.toUserMessage()) }
        }
    } }
    companion object { fun factory(c:AppContainer)=viewModelFactory { initializer { DashboardViewModel(c) } } }
}
private fun period():AnalyticsQuery { val today=LocalDate.now(Formatters.displayZone); return AnalyticsQuery(today.withDayOfMonth(1),today) }
data class AnalyticsState(val loading:Boolean=true,val error:String?=null,val data:AnalyticsData?=null,
    val query:AnalyticsQuery=period(),val cities:List<City> = emptyList(),val stations:List<StationSummary> = emptyList(),val filtersError:String?=null)
class AnalyticsViewModel(private val c:AppContainer):ViewModel() {
    private val _state=MutableStateFlow(AnalyticsState()); val state=_state.asStateFlow(); private var job:Job?=null
    init { filters() }
    fun filters() { viewModelScope.launch {
        when(val r=c.adminStationRepository.cities()) {
            is AppResult.Success->_state.update { it.copy(cities=r.value,filtersError=null) }
            is AppResult.Failure->{ _state.update { it.copy(filtersError=r.error.toUserMessage()) }; return@launch }
        }
        val list=mutableListOf<StationSummary>(); var page=1
        while(true) { when(val r=c.adminStationRepository.stations(StationQuery(),page,100)) {
            is AppResult.Success->{ list.addAll(r.value.items); if(list.size>=r.value.total || r.value.items.isEmpty())break; page++ }
            is AppResult.Failure->{ _state.update { it.copy(filtersError=r.error.toUserMessage()) }; return@launch }
        } }
        _state.update { it.copy(stations=list) }
    } }
    fun query(q:AnalyticsQuery) { _state.update { it.copy(query=q) }; load() }
    fun load() {
        job?.cancel(); val q=_state.value.query
        if(q.from>q.to || java.time.temporal.ChronoUnit.DAYS.between(q.from,q.to)>365) {
            _state.update { it.copy(loading=false,data=null,error="Оберіть коректний період до 366 днів") }; return
        }
        _state.update { it.copy(loading=true,error=null,data=null) }; job=viewModelScope.launch {
            when(val r=c.adminDataRepository.analytics(q)) {
                is AppResult.Success->_state.update { it.copy(loading=false,data=r.value) }
                is AppResult.Failure->_state.update { it.copy(loading=false,error=r.error.toUserMessage()) }
            }
        }
    }
    companion object { fun factory(c:AppContainer)=viewModelFactory { initializer { AnalyticsViewModel(c) } } }
}
data class ClientsState(val loading:Boolean=true,val more:Boolean=false,val error:String?=null,val items:List<Client> = emptyList(),
    val total:Int=0,val page:Int=0,val search:String="",val status:String="all")
class ClientsViewModel(private val c:AppContainer):ViewModel() {
    private val _state=MutableStateFlow(ClientsState()); val state=_state.asStateFlow(); private var job:Job?=null
    fun filter(search:String,status:String) { _state.update { it.copy(search=search,status=status) }; load() }
    fun load(more:Boolean=false) {
        if(more && (_state.value.loading || _state.value.more))return
        job?.cancel(); val s=_state.value; val page=if(more)s.page+1 else 1
        _state.update { it.copy(loading=!more,more=more,error=null) }; job=viewModelScope.launch {
            when(val r=c.adminDataRepository.clients(s.search,s.status,page)) {
                is AppResult.Success->_state.update { it.copy(loading=false,more=false,items=if(more)(it.items+r.value.items).distinctBy { row->row.id } else r.value.items,total=r.value.total,page=r.value.page) }
                is AppResult.Failure->_state.update { it.copy(loading=false,more=false,error=r.error.toUserMessage()) }
            }
        }
    }
    companion object { fun factory(c:AppContainer)=viewModelFactory { initializer { ClientsViewModel(c) } } }
}
data class ClientState(val loading:Boolean=true,val saving:Boolean=false,val error:String?=null,val data:Client?=null,val confirm:Boolean=false)
class ClientViewModel(private val c:AppContainer,private val id:Long):ViewModel() {
    private val _state=MutableStateFlow(ClientState()); val state=_state.asStateFlow()
    fun load() { _state.update { it.copy(loading=true,error=null) }; viewModelScope.launch {
        when(val r=c.adminDataRepository.client(id)) {
            is AppResult.Success->_state.update { it.copy(loading=false,data=r.value) }
            is AppResult.Failure->_state.update { it.copy(loading=false,error=r.error.toUserMessage()) }
        }
    } }
    fun confirm(value:Boolean) { _state.update { it.copy(confirm=value) } }
    fun toggle() {
        val data=_state.value.data?:return; if(_state.value.saving || data.role!="USER")return
        _state.update { it.copy(saving=true,confirm=false,error=null) }; viewModelScope.launch {
            when(val r=c.adminDataRepository.status(id,!data.active)) {
                is AppResult.Success->{ _state.update { it.copy(saving=false) }; load() }
                is AppResult.Failure->_state.update { it.copy(saving=false,error=r.error.toUserMessage()) }
            }
        }
    }
    companion object { fun factory(c:AppContainer,id:Long)=viewModelFactory { initializer { ClientViewModel(c,id) } } }
}
