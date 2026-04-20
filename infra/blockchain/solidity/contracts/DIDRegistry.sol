// SPDX-License-Identifier: MIT
pragma solidity ^0.8.0;

/**
 * @title DIDRegistry
 * @dev 可信数据空间去中心化身份注册合约
 * 存储节点 DID 与公钥/访问凭证字典的映射
 */
contract DIDRegistry {
    address public owner;
    mapping(address => bool) public registrars;
    
    struct DidRecord {
        string documentInfo;
        uint256 createdAt;
        uint256 updatedAt;
        bool active;
    }

    mapping(string => DidRecord) private _didRecords;
    string[] private _didIndex;

    event DIDRegistered(string indexed did, string documentInfo);
    event DIDUpdated(string indexed did, string documentInfo);
    event DIDReactivated(string indexed did, string documentInfo);
    event DIDDeactivated(string indexed did);
    event RegistrarUpdated(address indexed registrar, bool enabled);
    event OwnershipTransferred(address indexed previousOwner, address indexed newOwner);

    modifier onlyOwner() {
        require(msg.sender == owner, "Only owner can perform this action");
        _;
    }

    modifier onlyRegistrar() {
        require(registrars[msg.sender], "Only authorized registrar can perform this action");
        _;
    }

    constructor() {
        owner = msg.sender;
        registrars[msg.sender] = true;
        emit RegistrarUpdated(msg.sender, true);
    }

    function setRegistrar(address _registrar, bool _enabled) public onlyOwner {
        require(_registrar != address(0), "Registrar must be a valid address");
        registrars[_registrar] = _enabled;
        emit RegistrarUpdated(_registrar, _enabled);
    }

    function transferOwnership(address _newOwner) public onlyOwner {
        require(_newOwner != address(0), "New owner must be a valid address");
        emit OwnershipTransferred(owner, _newOwner);
        owner = _newOwner;
    }

    function registerDID(string memory _did, string memory _docInfo) public onlyRegistrar {
        require(bytes(_did).length > 0, "DID must not be empty");
        require(bytes(_docInfo).length > 0, "DID document must not be empty");
        require(!didExists(_did), "DID already exists");

        _didRecords[_did] = DidRecord({
            documentInfo: _docInfo,
            createdAt: block.timestamp,
            updatedAt: block.timestamp,
            active: true
        });
        _didIndex.push(_did);
        
        emit DIDRegistered(_did, _docInfo);
    }

    function updateDID(string memory _did, string memory _docInfo) public onlyRegistrar {
        require(didExists(_did), "DID does not exist");
        require(_didRecords[_did].active, "DID is inactive");
        require(bytes(_docInfo).length > 0, "DID document must not be empty");

        _didRecords[_did].documentInfo = _docInfo;
        _didRecords[_did].updatedAt = block.timestamp;

        emit DIDUpdated(_did, _docInfo);
    }

    function reactivateDID(string memory _did, string memory _docInfo) public onlyRegistrar {
        require(didExists(_did), "DID does not exist");
        require(!_didRecords[_did].active, "DID is already active");
        require(bytes(_docInfo).length > 0, "DID document must not be empty");

        _didRecords[_did].documentInfo = _docInfo;
        _didRecords[_did].updatedAt = block.timestamp;
        _didRecords[_did].active = true;

        emit DIDReactivated(_did, _docInfo);
    }

    function getDIDDocument(string memory _did) public view returns (string memory) {
        require(_didRecords[_did].active, "DID is inactive or not found");
        return _didRecords[_did].documentInfo;
    }

    function getDIDMetadata(string memory _did) public view returns (bool active, uint256 createdAt, uint256 updatedAt) {
        require(didExists(_did), "DID does not exist");
        DidRecord storage record = _didRecords[_did];
        return (record.active, record.createdAt, record.updatedAt);
    }

    function getDIDRecord(string memory _did) public view returns (
        string memory documentInfo,
        bool active,
        uint256 createdAt,
        uint256 updatedAt
    ) {
        require(didExists(_did), "DID does not exist");
        DidRecord storage record = _didRecords[_did];
        return (record.documentInfo, record.active, record.createdAt, record.updatedAt);
    }

    function getDidCount() public view returns (uint256) {
        return _didIndex.length;
    }

    function getDidAt(uint256 index) public view returns (string memory) {
        require(index < _didIndex.length, "Index out of range");
        return _didIndex[index];
    }

    function didExists(string memory _did) public view returns (bool) {
        return bytes(_didRecords[_did].documentInfo).length > 0;
    }

    function isDidActive(string memory _did) public view returns (bool) {
        return _didRecords[_did].active;
    }
    
    function deactivateDID(string memory _did) public onlyRegistrar {
        require(_didRecords[_did].active, "DID is already inactive");
        _didRecords[_did].active = false;
        _didRecords[_did].updatedAt = block.timestamp;
        
        emit DIDDeactivated(_did);
    }
}
